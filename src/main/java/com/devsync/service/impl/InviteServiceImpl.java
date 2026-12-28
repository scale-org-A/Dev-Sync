package com.devsync.service.impl;

import com.devsync.domain.entity.Group;
import com.devsync.domain.entity.GroupMember;
import com.devsync.domain.entity.InviteToken;
import com.devsync.domain.enums.ApprovalStatus;
import com.devsync.dto.request.GenerateInviteRequest;
import com.devsync.dto.response.InviteResponse;
import com.devsync.exception.InviteTokenException;
import com.devsync.exception.ResourceNotFoundException;
import com.devsync.repository.GroupMemberRepository;
import com.devsync.repository.GroupRepository;
import com.devsync.repository.InviteTokenRepository;
import com.devsync.repository.UserRepository;
import com.devsync.service.InviteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InviteServiceImpl implements InviteService {

        private final InviteTokenRepository inviteTokenRepository;
        private final GroupRepository groupRepository;
        private final UserRepository userRepository;
        private final GroupMemberRepository memberRepository;

        @Value("${devsync.base-url}")
        private String baseUrl;

        @Override
        public InviteResponse generateInvite(String groupId, String createdById,
                        GenerateInviteRequest request) {
                Group group = groupRepository.findById(groupId)
                                .orElseThrow(() -> new ResourceNotFoundException("Group", groupId));
                var creator = userRepository.findById(createdById)
                                .orElseThrow(() -> new ResourceNotFoundException("User", createdById));

                // CSPRNG token — never use UUID for security tokens (UUID v4 is not CSPRNG)
                byte[] raw = new byte[32];
                new SecureRandom().nextBytes(raw);
                String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);

                Instant expiresAt = Instant.now().plus(request.getTtlHours(), ChronoUnit.HOURS);

                InviteToken invite = InviteToken.builder()
                                .token(token)
                                .groupId(groupId)
                                .groupName(group.getName())
                                .createdById(createdById)
                                .createdByUsername(creator.getUsername())
                                .expiresAt(expiresAt)
                                .maxUses(request.getMaxUses())
                                .createdAt(Instant.now())
                                .build();

                inviteTokenRepository.save(invite);
                log.info("Invite generated for group {} by {}", groupId, creator.getUsername());

                return InviteResponse.builder()
                                .token(token)
                                .inviteUrl(baseUrl + "/api/invite/" + token)
                                .groupId(groupId)
                                .groupName(group.getName())
                                .expiresAt(expiresAt)
                                .maxUses(request.getMaxUses())
                                .usedCount(0)
                                .valid(true)
                                .build();
        }

        @Override
        public InviteResponse previewInvite(String token) {
                InviteToken invite = inviteTokenRepository.findByToken(token)
                                .orElseThrow(() -> new InviteTokenException("Invite link not found"));
                validateToken(invite);
                return InviteResponse.builder()
                                .token(invite.getToken())
                                .inviteUrl(baseUrl + "/api/invite/" + token)
                                .groupId(invite.getGroupId())
                                .groupName(invite.getGroupName())
                                .expiresAt(invite.getExpiresAt())
                                .maxUses(invite.getMaxUses())
                                .usedCount(invite.getUsedCount())
                                .valid(true)
                                .build();
        }

        @Override
        @CacheEvict(value = "groupMembers", allEntries = true)
        public void useInvite(String token, String userId) {
                InviteToken invite = inviteTokenRepository.findByToken(token)
                                .orElseThrow(() -> new InviteTokenException("Invalid invite link"));
                validateToken(invite);

                // Idempotency: if already a member, return silently
                if (memberRepository.existsByGroupIdAndUserId(invite.getGroupId(), userId)) {
                        log.info("User {} already a member of group {}", userId, invite.getGroupId());
                        return;
                }

                var user = userRepository.findById(userId)
                                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

                GroupMember member = GroupMember.builder()
                                .groupId(invite.getGroupId())
                                .userId(userId)
                                .username(user.getUsername())
                                .approvalStatus(ApprovalStatus.PENDING)
                                .joinedAt(Instant.now())
                                .build();
                memberRepository.save(member);

                // Increment use counter atomically (for true concurrency safety, use
                // findAndModify)
                invite.setUsedCount(invite.getUsedCount() + 1);
                inviteTokenRepository.save(invite);

                log.info("User {} joined group {} via invite (PENDING approval)", userId, invite.getGroupId());
        }

        @Override
        public void revokeInvite(String token, String groupId) {
                InviteToken invite = inviteTokenRepository.findByToken(token)
                                .orElseThrow(() -> new ResourceNotFoundException("Invite token", token));
                if (!invite.getGroupId().equals(groupId)) {
                        throw new InviteTokenException("Token does not belong to this group");
                }
                invite.setRevoked(true);
                inviteTokenRepository.save(invite);
                log.info("Invite token revoked for group {}", groupId);
        }

        @Override
        public List<InviteResponse> getGroupInvites(String groupId) {
                return inviteTokenRepository.findByGroupId(groupId).stream()
                                .map(inv -> InviteResponse.builder()
                                                .token(inv.getToken())
                                                .inviteUrl(baseUrl + "/api/invite/" + inv.getToken())
                                                .groupId(inv.getGroupId())
                                                .groupName(inv.getGroupName())
                                                .expiresAt(inv.getExpiresAt())
                                                .maxUses(inv.getMaxUses())
                                                .usedCount(inv.getUsedCount())
                                                .valid(!inv.isRevoked() && Instant.now().isBefore(inv.getExpiresAt()))
                                                .build())
                                .toList();
        }

        private void validateToken(InviteToken invite) {
                if (invite.isRevoked()) {
                        throw new InviteTokenException("This invite link has been revoked");
                }
                if (Instant.now().isAfter(invite.getExpiresAt())) {
                        throw new InviteTokenException("This invite link has expired");
                }
                if (invite.getMaxUses() != -1 && invite.getUsedCount() >= invite.getMaxUses()) {
                        throw new InviteTokenException("This invite link has reached its usage limit");
                }
        }
}
