package com.devsync.service.impl;

import com.devsync.domain.entity.Group;
import com.devsync.domain.entity.GroupMember;
import com.devsync.domain.enums.ApprovalStatus;
import com.devsync.dto.request.CreateGroupRequest;
import com.devsync.dto.response.GroupResponse;
import com.devsync.dto.response.MemberResponse;
import com.devsync.exception.ResourceNotFoundException;
import com.devsync.repository.GroupMemberRepository;
import com.devsync.repository.GroupRepository;
import com.devsync.repository.UserRepository;
import com.devsync.service.GroupService;
import com.devsync.websocket.ActivityBroadcaster;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class GroupServiceImpl implements GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final ActivityBroadcaster broadcaster;

    @Override
    public Group createGroup(CreateGroupRequest request, String leadId) {
        var lead = userRepository.findById(leadId)
                .orElseThrow(() -> new ResourceNotFoundException("User", leadId));

        Group group = Group.builder()
                .name(request.getName())
                .description(request.getDescription())
                .repositoryUrl(request.getRepositoryUrl())
                .createdById(leadId)
                .createdByUsername(lead.getUsername())
                .build();

        Group saved = groupRepository.save(group);
        log.info("Group created: '{}' by {}", saved.getName(), lead.getUsername());
        return saved;
    }

    @Override
    public Group getGroupById(String groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", groupId));
    }

    @Override
    public GroupResponse toResponse(Group group) {
        long memberCount = memberRepository.findByGroupIdAndApprovalStatus(
                group.getId(), ApprovalStatus.APPROVED).size();
        return GroupResponse.builder()
                .id(group.getId())
                .name(group.getName())
                .description(group.getDescription())
                .repositoryUrl(group.getRepositoryUrl())
                .createdById(group.getCreatedById())
                .createdByUsername(group.getCreatedByUsername())
                .memberCount((int) memberCount)
                .createdAt(group.getCreatedAt())
                .build();
    }

    @Override
    @Cacheable(value = "groupMembers", key = "#groupId + ':' + #status")
    public Page<MemberResponse> getMembers(String groupId, ApprovalStatus status, Pageable pageable) {
        return memberRepository.findByGroupIdAndApprovalStatus(groupId, status, pageable)
                .map(this::toMemberResponse);
    }

    @Override
    @CacheEvict(value = "groupMembers", key = "#groupId + ':*'", allEntries = true)
    public void updateMemberStatus(String groupId, String userId, ApprovalStatus newStatus) {
        groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", groupId));

        GroupMember member = memberRepository.findByGroupIdAndUserId(groupId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Membership not found for user " + userId + " in group " + groupId));

        ApprovalStatus oldStatus = member.getApprovalStatus();
        member.setApprovalStatus(newStatus);
        memberRepository.save(member);

        log.info("Member {} status changed: {} -> {} in group {}", userId, oldStatus, newStatus, groupId);

        if (newStatus == ApprovalStatus.APPROVED) {
            broadcaster.broadcastMemberApproved(groupId, userId, member.getUsername());
        }
    }

    @Override
    public List<Group> getGroupsByLead(String leadId) {
        return groupRepository.findByCreatedById(leadId);
    }

    @Override
    public Page<GroupResponse> getGroupsForUser(String userId, Pageable pageable) {
        // Groups owned by the user (as TEAM_LEAD)
        List<Group> ownedGroups = groupRepository.findByCreatedById(userId);

        // Groups where user is approved member
        List<String> memberGroupIds = memberRepository
                .findByUserId(userId)
                .stream()
                .filter(m -> m.getApprovalStatus() == ApprovalStatus.APPROVED)
                .map(GroupMember::getGroupId)
                .collect(Collectors.toList());

        Set<String> ownedIds = ownedGroups.stream()
                .map(Group::getId)
                .collect(Collectors.toSet());

        List<Group> memberGroups = groupRepository.findAllById(memberGroupIds).stream()
                .filter(g -> !ownedIds.contains(g.getId()))
                .collect(Collectors.toList());

        List<Group> allGroups = new ArrayList<>(ownedGroups);
        allGroups.addAll(memberGroups);

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), allGroups.size());
        List<GroupResponse> pageContent = (start > allGroups.size())
                ? List.of()
                : allGroups.subList(start, end).stream().map(this::toResponse).collect(Collectors.toList());

        return new PageImpl<>(pageContent, pageable, allGroups.size());
    }

    private MemberResponse toMemberResponse(GroupMember m) {
        return MemberResponse.builder()
                .id(m.getId())
                .userId(m.getUserId())
                .username(m.getUsername())
                .groupId(m.getGroupId())
                .approvalStatus(m.getApprovalStatus())
                .permissions(m.getPermissions())
                .joinedAt(m.getJoinedAt())
                .build();
    }
}
