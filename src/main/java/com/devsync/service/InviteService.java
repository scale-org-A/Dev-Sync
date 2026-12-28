package com.devsync.service;

import com.devsync.dto.request.GenerateInviteRequest;
import com.devsync.dto.response.InviteResponse;

import java.util.List;

public interface InviteService {
    InviteResponse generateInvite(String groupId, String createdById, GenerateInviteRequest request);

    InviteResponse previewInvite(String token);

    void useInvite(String token, String userId);

    void revokeInvite(String token, String groupId);

    List<InviteResponse> getGroupInvites(String groupId);
}
