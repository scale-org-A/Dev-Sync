package com.devsync;

import com.devsync.domain.enums.Role;
import com.devsync.dto.request.CreateGroupRequest;
import com.devsync.dto.request.LoginRequest;
import com.devsync.dto.request.RegisterRequest;
import com.devsync.dto.response.AuthResponse;
import com.devsync.dto.response.GroupResponse;
import com.devsync.dto.response.InviteResponse;
import com.devsync.repository.GroupMemberRepository;
import com.devsync.repository.GroupRepository;
import com.devsync.repository.InviteTokenRepository;
import com.devsync.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration test for the invite-link + member approval workflow.
 *
 * Uses @TestInstance(PER_CLASS) so that:
 * 1. @BeforeAll can be non-static and use @Autowired repositories directly.
 * 2. Instance fields (leadToken, groupId, etc.) are naturally shared across
 * all @Test methods in the same test class instance without needing `static`.
 *
 * Flow under test:
 * 1. TEAM_LEAD registers + logs in
 * 2. TEAM_LEAD creates a group
 * 3. TEAM_LEAD generates an invite link
 * 4. MEMBER registers + logs in
 * 5. MEMBER previews the invite (public endpoint)
 * 6. MEMBER uses the invite → status PENDING
 * 7. TEAM_LEAD approves the member
 * 8. TEAM_LEAD fetches APPROVED members — member appears
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class InviteIntegrationTest extends BaseIntegrationTest {

    @Autowired
    TestRestTemplate restTemplate;
    @Autowired
    UserRepository userRepository;
    @Autowired
    GroupRepository groupRepository;
    @Autowired
    GroupMemberRepository memberRepository;
    @Autowired
    InviteTokenRepository inviteTokenRepository;

    // Shared state across ordered test methods (non-static works with PER_CLASS)
    private String leadToken;
    private String memberToken;
    private String memberId;
    private String groupId;
    private String inviteToken;

    @BeforeAll
    void clearAll() {
        userRepository.deleteAll();
        groupRepository.deleteAll();
        memberRepository.deleteAll();
        inviteTokenRepository.deleteAll();
    }

    // ── Step 1: TEAM_LEAD registers ───────────────────────────────────────────

    @Test
    @Order(1)
    void step1_leadRegisters() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("lead@invite.test");
        req.setUsername("invitelead");
        req.setPassword("LeadPass1!");
        req.setRole(Role.TEAM_LEAD);

        ResponseEntity<AuthResponse> resp = restTemplate.postForEntity(
                apiUrl("/api/auth/register"), req, AuthResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody()).isNotNull();
        leadToken = resp.getBody().getAccessToken();
        assertThat(leadToken).isNotBlank();
    }

    // ── Step 2: TEAM_LEAD creates a group ─────────────────────────────────────

    @Test
    @Order(2)
    void step2_leadCreatesGroup() {
        assumeNotNull("leadToken", leadToken);
        CreateGroupRequest req = new CreateGroupRequest();
        req.setName("Alpha Squad");
        req.setDescription("Integration test group");

        ResponseEntity<GroupResponse> resp = restTemplate.exchange(
                apiUrl("/api/groups"), HttpMethod.POST,
                new HttpEntity<>(req, bearerHeaders(leadToken)), GroupResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        groupId = resp.getBody().getId();
        assertThat(groupId).isNotBlank();
    }

    // ── Step 3: TEAM_LEAD generates an invite ─────────────────────────────────

    @Test
    @Order(3)
    void step3_leadGeneratesInvite() {
        assumeNotNull("leadToken", leadToken);
        assumeNotNull("groupId", groupId);
        Map<String, Object> body = Map.of("ttlHours", 24, "maxUses", -1);

        ResponseEntity<InviteResponse> resp = restTemplate.exchange(
                apiUrl("/api/groups/" + groupId + "/invites"), HttpMethod.POST,
                new HttpEntity<>(body, bearerHeaders(leadToken)), InviteResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        inviteToken = resp.getBody().getToken();
        assertThat(inviteToken).isNotBlank();
        assertThat(resp.getBody().isValid()).isTrue();
    }

    // ── Step 4: MEMBER registers ──────────────────────────────────────────────

    @Test
    @Order(4)
    void step4_memberRegisters() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("member@invite.test");
        req.setUsername("invitemember");
        req.setPassword("MemberPass1!");
        req.setRole(Role.MEMBER);

        ResponseEntity<AuthResponse> resp = restTemplate.postForEntity(
                apiUrl("/api/auth/register"), req, AuthResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody()).isNotNull();
        memberToken = resp.getBody().getAccessToken();
        memberId = resp.getBody().getUser().getId();
        assertThat(memberToken).isNotBlank();
    }

    // ── Step 5: Preview invite (public endpoint — no auth required) ───────────

    @Test
    @Order(5)
    void step5_previewInvite_isPublic() {
        assumeNotNull("inviteToken", inviteToken);

        ResponseEntity<InviteResponse> resp = restTemplate.getForEntity(
                apiUrl("/api/invite/" + inviteToken), InviteResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getGroupName()).isEqualTo("Alpha Squad");
        assertThat(resp.getBody().isValid()).isTrue();
    }

    // ── Step 6: MEMBER uses invite → status PENDING ───────────────────────────

    @Test
    @Order(6)
    void step6_memberUsesInvite_statusIsPending() {
        assumeNotNull("inviteToken", inviteToken);
        assumeNotNull("memberToken", memberToken);

        ResponseEntity<Map> resp = restTemplate.exchange(
                apiUrl("/api/invite/" + inviteToken + "/join"), HttpMethod.POST,
                new HttpEntity<>(bearerHeaders(memberToken)), Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().get("status")).isEqualTo("PENDING");
        assertThat(memberRepository.existsByGroupIdAndUserId(groupId, memberId)).isTrue();
    }

    // ── Step 7: TEAM_LEAD approves member ─────────────────────────────────────

    @Test
    @Order(7)
    void step7_leadApprovesMember() {
        assumeNotNull("leadToken", leadToken);
        assumeNotNull("memberId", memberId);
        assumeNotNull("groupId", groupId);
        Map<String, String> body = Map.of("status", "APPROVED");

        ResponseEntity<Void> resp = restTemplate.exchange(
                apiUrl("/api/groups/" + groupId + "/members/" + memberId + "/status"),
                HttpMethod.PUT, new HttpEntity<>(body, bearerHeaders(leadToken)), Void.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // ── Step 8: APPROVED member appears in member list ────────────────────────

    @Test
    @Order(8)
    void step8_approvedMemberAppearsInList() {
        assumeNotNull("leadToken", leadToken);
        assumeNotNull("groupId", groupId);

        ResponseEntity<String> resp = restTemplate.exchange(
                apiUrl("/api/groups/" + groupId + "/members?status=APPROVED"),
                HttpMethod.GET, new HttpEntity<>(bearerHeaders(leadToken)), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("invitemember");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private HttpHeaders bearerHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    /**
     * Skip this test (with a clear message) if a previous step's state is missing.
     */
    private void assumeNotNull(String name, String value) {
        org.junit.jupiter.api.Assumptions.assumeTrue(
                value != null && !value.isBlank(),
                "Skipping: prior step did not set '" + name + "'");
    }
}
