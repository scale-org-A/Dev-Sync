package com.devsync.repository;

import com.devsync.domain.entity.GroupMember;
import com.devsync.domain.enums.ApprovalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroupMemberRepository extends MongoRepository<GroupMember, String> {

    Optional<GroupMember> findByGroupIdAndUserId(String groupId, String userId);

    boolean existsByGroupIdAndUserId(String groupId, String userId);

    boolean existsByGroupIdAndUserIdAndApprovalStatus(
            String groupId, String userId, ApprovalStatus status);

    Page<GroupMember> findByGroupIdAndApprovalStatus(
            String groupId, ApprovalStatus status, Pageable pageable);

    List<GroupMember> findByGroupId(String groupId);

    List<GroupMember> findByGroupIdAndApprovalStatus(String groupId, ApprovalStatus status);

    List<GroupMember> findByUserId(String userId);
}
