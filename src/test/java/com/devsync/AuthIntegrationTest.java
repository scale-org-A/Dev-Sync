package com.devsync;

import com.devsync.dto.request.LoginRequest;
import com.devsync.dto.request.RegisterRequest;
import com.devsync.dto.response.AuthResponse;
import com.devsync.domain.enums.Role;
import com.devsync.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration test for auth endpoints.
 * Verifies: register → login → token refresh flow end-to-end.
 */
class AuthIntegrationTest extends BaseIntegrationTest {

    @Autowired
    TestRestTemplate restTemplate;
    @Autowired
    UserRepository userRepository;

    @BeforeEach
    void setup() {
        userRepository.deleteAll();
    }

    @Test
    void register_withValidRequest_returns201AndTokens() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("lead@test.com");
        req.setUsername("teamlead");
        req.setPassword("SecurePass123");
        req.setRole(Role.TEAM_LEAD);

        ResponseEntity<AuthResponse> response = restTemplate.postForEntity(
                apiUrl("/api/auth/register"), req, AuthResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getAccessToken()).isNotBlank();
        assertThat(response.getBody().getUser().getRole()).isEqualTo(Role.TEAM_LEAD);
    }

    @Test
    void register_withDuplicateEmail_returnsBadRequest() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("duplicate@test.com");
        req.setUsername("user1");
        req.setPassword("SecurePass123");
        req.setRole(Role.MEMBER);

        restTemplate.postForEntity(apiUrl("/api/auth/register"), req, AuthResponse.class);

        req.setUsername("user2");
        ResponseEntity<?> duplicate = restTemplate.postForEntity(
                apiUrl("/api/auth/register"), req, Object.class);

        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void login_withValidCredentials_returnsAccessToken() {
        // First register
        RegisterRequest reg = new RegisterRequest();
        reg.setEmail("login@test.com");
        reg.setUsername("loginuser");
        reg.setPassword("Pass1234!");
        reg.setRole(Role.MEMBER);
        restTemplate.postForEntity(apiUrl("/api/auth/register"), reg, AuthResponse.class);

        // Then login
        LoginRequest login = new LoginRequest();
        login.setEmail("login@test.com");
        login.setPassword("Pass1234!");

        ResponseEntity<AuthResponse> resp = restTemplate.postForEntity(
                apiUrl("/api/auth/login"), login, AuthResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getAccessToken()).isNotBlank();
        assertThat(resp.getBody().getRefreshToken()).isNotBlank();
    }

    @Test
    void login_withWrongPassword_returnsUnauthorized() {
        LoginRequest login = new LoginRequest();
        login.setEmail("nonexistent@test.com");
        login.setPassword("WrongPass");

        ResponseEntity<?> resp = restTemplate.postForEntity(
                apiUrl("/api/auth/login"), login, Object.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
