package com.devsync.security;

import com.devsync.domain.enums.ApprovalStatus;
import com.devsync.repository.GroupMemberRepository;
import com.devsync.repository.GroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Group-level security guard used in @PreAuthorize SpEL expressions.
 *
 * By making this a @Service bean named "groupSecurityService", Spring
 * Security's
 * 
 * @PreAuthorize can reference it as @groupSecurityService.methodName(args).
 *
 *               Example:
 *               @PreAuthorize("@groupSecurityService.isOwner(#groupId,
 *               authentication)")
 */
@Service("groupSecurityService")
@RequiredArgsConstructor
public class GroupSecurityService {

    private final GroupRepository groupRepo;
    private final GroupMemberRepository memberRepo;

    /**
     * Returns true if the authenticated user is the group's creator (TEAM_LEAD).
     */
    public boolean isOwner(String groupId, Authentication auth) {
        String userId = extractUserId(auth);
        return groupRepo.existsByIdAndCreatedById(groupId, userId);
    }

    /**
     * Returns true if the authenticated user is an APPROVED member of this group.
     */
    public boolean isApprovedMember(String groupId, Authentication auth) {
        String userId = extractUserId(auth);
        return memberRepo.existsByGroupIdAndUserIdAndApprovalStatus(
                groupId, userId, ApprovalStatus.APPROVED);
    }

    /**
     * Returns true if the user is the group owner OR an approved member.
     * Used for read-level access checks.
     */
    public boolean isOwnerOrApprovedMember(String groupId, Authentication auth) {
        return isOwner(groupId, auth) || isApprovedMember(groupId, auth);
    }

    private String extractUserId(Authentication auth) {
        if (auth.getPrincipal() instanceof UserDetailsImpl ud) {
            return ud.getId();
        }
        throw new IllegalStateException("Unexpected principal type: " + auth.getPrincipal());
    }
}
