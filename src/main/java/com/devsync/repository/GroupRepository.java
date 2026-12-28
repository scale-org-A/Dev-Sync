package com.devsync.repository;

import com.devsync.domain.entity.Group;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupRepository extends MongoRepository<Group, String> {

    List<Group> findByCreatedById(String createdById);

    boolean existsByIdAndCreatedById(String id, String createdById);

    /** Used by scheduler to find groups that have a repo URL configured */
    List<Group> findByRepositoryUrlNotNull();
}
