package com.devsync.repository;

import com.devsync.domain.entity.Branch;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BranchRepository extends MongoRepository<Branch, String> {

    List<Branch> findByGroupId(String groupId);

    Optional<Branch> findByGroupIdAndBranchName(String groupId, String branchName);

    boolean existsByGroupIdAndBranchName(String groupId, String branchName);
}
