package com.devsync.repository;

import com.devsync.domain.entity.InviteToken;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InviteTokenRepository extends MongoRepository<InviteToken, String> {

    Optional<InviteToken> findByToken(String token);

    List<InviteToken> findByGroupId(String groupId);

    boolean existsByToken(String token);
}
