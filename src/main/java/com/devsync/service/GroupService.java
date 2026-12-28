package com.devsync.service;

import com.devsync.domain.entity.Group;
import com.devsync.domain.enums.ApprovalStatus;
import com.devsync.dto.request.CreateGroupRequest;
import com.devsync.dto.response.GroupResponse;
import com.devsync.dto.response.MemberResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface GroupService {
    Group createGroup(CreateGroupRequest request, String leadId);

    Group getGroupById(String groupId);

    GroupResponse toResponse(Group group);

    Page<MemberResponse> getMembers(String groupId, ApprovalStatus status, Pageable pageable);

    void updateMemberStatus(String groupId, String userId, ApprovalStatus newStatus);

    List<Group> getGroupsByLead(String leadId);

    Page<GroupResponse> getGroupsForUser(String userId, Pageable pageable);
}
