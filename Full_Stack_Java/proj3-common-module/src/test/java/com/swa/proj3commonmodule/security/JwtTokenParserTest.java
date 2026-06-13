package com.swa.proj3commonmodule.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.swa.proj3commonmodule.security.enums.UserRole;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;

import java.util.Base64;
import java.util.Date;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenParserTest {

    private static final String SECRET = "parser-test-secret";

    @Test
    void extractsBearerTokenFromAuthorizationHeader() {
        JwtTokenParser parser = new JwtTokenParser(SECRET);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer abc.def.ghi");

        assertEquals("abc.def.ghi", parser.getTokenFromRequestHeader(request));
    }

    @Test
    void returnsNullWhenAuthorizationHeaderIsNotBearer() {
        JwtTokenParser parser = new JwtTokenParser(SECRET);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic abc");

        assertNull(parser.getTokenFromRequestHeader(request));
    }

    @Test
    void validatesAndBuildsAuthenticationFromToken() throws Exception {
        JwtTokenParser parser = new JwtTokenParser(SECRET);
        MockHttpServletRequest request = new MockHttpServletRequest();
        String token = tokenWithExpiry(new Date(System.currentTimeMillis() + 60_000));

        assertTrue(parser.validateToken(token, request));
        Authentication authentication = parser.getAuthenticationFromTokenString(token, request);

        assertTrue(authentication.isAuthenticated());
        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        assertEquals(42L, principal.getId());
        assertEquals("candidate@example.com", principal.getUsername());
        assertTrue(principal.getUserRoles().contains(UserRole.ROLE_CANDIDATE));
    }

    @Test
    void invalidTokenSetsRequestAttribute() {
        JwtTokenParser parser = new JwtTokenParser(SECRET);
        MockHttpServletRequest request = new MockHttpServletRequest();

        assertFalse(parser.validateToken("not-a-jwt", request));
        assertEquals("Invalid: JWT token", request.getAttribute("invalid"));
    }

    private String tokenWithExpiry(Date expiration) throws Exception {
        String encodedSecret = Base64.getEncoder().encodeToString(SECRET.getBytes());
        String roles = new ObjectMapper().writeValueAsString(Set.of(UserRole.ROLE_CANDIDATE.name()));
        return Jwts.builder()
                .claim("userId", "42")
                .claim("username", "candidate@example.com")
                .claim("roles", roles)
                .setIssuedAt(new Date())
                .setExpiration(expiration)
                .signWith(SignatureAlgorithm.HS256, encodedSecret)
                .compact();
    }
}
