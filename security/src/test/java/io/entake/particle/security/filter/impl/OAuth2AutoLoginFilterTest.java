package io.entake.particle.security.filter.impl;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.proc.SimpleSecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import io.entake.particle.security.config.SecurityConfiguration;
import junit.framework.TestCase;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedCredentialsNotFoundException;

import jakarta.servlet.ServletException;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class OAuth2AutoLoginFilterTest extends TestCase {
    private static final String ISSUER = "https://identity.example.com/pool";
    private static final String CLIENT_ID = "expected-client";

    public void testAcceptsTokenForConfiguredClient() {
        assertTrue(filter().checkClientId(claimsWithAudience(CLIENT_ID)));
    }

    public void testRejectsTokenForDifferentClient() {
        assertFalse(filter().checkClientId(claimsWithAudience("another-client")));
    }

    public void testRejectsTokenWithoutAudience() {
        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder().issuer(ISSUER).build();

        assertFalse(filter().checkClientId(claimsSet));
    }

    public void testAcceptsCognitoAccessTokenForConfiguredClientWithoutAudience() {
        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .claim("client_id", CLIENT_ID)
                .claim("token_use", "access")
                .build();

        assertTrue(filter().checkClientId(claimsSet));
    }

    public void testRejectsCognitoAccessTokenForDifferentClient() {
        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .claim("client_id", "another-client")
                .claim("token_use", "access")
                .build();

        assertFalse(filter().checkClientId(claimsSet));
    }

    public void testRejectsUnsupportedTokenUseEvenWhenAudienceMatches() {
        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(CLIENT_ID)
                .claim("token_use", "refresh")
                .build();

        assertFalse(filter().checkClientId(claimsSet));
    }

    public void testSuccessfulAuthenticationUsesSubjectAndConvertsGroupsToRoles() throws Exception {
        ConfigurableJWTProcessor<SimpleSecurityContext> processor = mock(ConfigurableJWTProcessor.class);
        when(processor.process("token", null)).thenReturn(claims("alice", ISSUER, CLIENT_ID, List.of("admin", "reviewer")));
        TestFilter filter = new TestFilter(mock(AuthenticationManager.class), processor, environment("groups", null));
        HttpServletRequest request = request("Bearer token");

        filter.authenticate(request, mock(HttpServletResponse.class));

        Authentication authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        assertEquals("alice", authentication.getPrincipal());
        assertEquals("token", authentication.getDetails());
        assertEquals(List.of("ROLE_ADMIN", "ROLE_REVIEWER"), authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).toList());
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    public void testSuccessfulAuthenticationAcceptsCognitoAccessTokenWithoutAudience() throws Exception {
        ConfigurableJWTProcessor<SimpleSecurityContext> processor = mock(ConfigurableJWTProcessor.class);
        when(processor.process("token", null)).thenReturn(new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject("alice")
                .claim("client_id", CLIENT_ID)
                .claim("token_use", "access")
                .build());
        TestFilter filter = new TestFilter(mock(AuthenticationManager.class), processor, environment(null, null));

        filter.authenticate(request("Bearer token"), mock(HttpServletResponse.class));

        Authentication authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        assertEquals("alice", authentication.getPrincipal());
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    public void testSuccessfulAuthenticationWorksWithoutConfiguredGroupsClaim() throws Exception {
        ConfigurableJWTProcessor<SimpleSecurityContext> processor = mock(ConfigurableJWTProcessor.class);
        when(processor.process("token", null)).thenReturn(claims("alice", ISSUER, CLIENT_ID, null));
        TestFilter filter = new TestFilter(mock(AuthenticationManager.class), processor, environment(null, null));

        filter.authenticate(request("Bearer token"), mock(HttpServletResponse.class));

        Authentication authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        assertTrue(authentication.getAuthorities().isEmpty());
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    public void testRejectsMissingHeaderWrongIssuerAndWrongClient() throws Exception {
        ConfigurableJWTProcessor<SimpleSecurityContext> processor = mock(ConfigurableJWTProcessor.class);
        when(processor.process("token", null)).thenReturn(claims("alice", ISSUER, "another-client", null));
        TestFilter filter = new TestFilter(mock(AuthenticationManager.class), processor, environment(null, null));

        assertRejected(filter, request(null));
        assertRejected(filter, request("Bearer token"));

        when(processor.process("token", null)).thenReturn(claims("alice", "https://wrong.example", CLIENT_ID, null));
        assertRejected(filter, request("Bearer token"));
    }

    public void testWrapsJwtProcessorFailuresAsAuthenticationFailure() throws Exception {
        ConfigurableJWTProcessor<SimpleSecurityContext> processor = mock(ConfigurableJWTProcessor.class);
        when(processor.process("token", null)).thenThrow(new JOSEException("invalid token"));
        TestFilter filter = new TestFilter(mock(AuthenticationManager.class), processor, environment(null, null));

        assertRejected(filter, request("Bearer token"));
    }

    public void testOptionsAndConfiguredPublicRoutesSkipAuthentication() throws Exception {
        TestFilter filter = new TestFilter(mock(AuthenticationManager.class), mock(ConfigurableJWTProcessor.class),
                environment(null, "/public/**"));
        FilterChain chain = mock(FilterChain.class);
        HttpServletResponse response = mock(HttpServletResponse.class);

        HttpServletRequest options = mock(HttpServletRequest.class);
        when(options.getMethod()).thenReturn("OPTIONS");
        filter.doFilter(options, response, chain);

        HttpServletRequest publicRequest = mock(HttpServletRequest.class);
        when(publicRequest.getMethod()).thenReturn("GET");
        when(publicRequest.getRequestURI()).thenReturn("/context/public/resource");
        filter.doFilter(publicRequest, response, chain);

        verify(chain).doFilter(options, response);
        verify(chain).doFilter(publicRequest, response);
    }

    public void testProtectedRouteDoesNotSkipPreAuthentication() throws Exception {
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
        when(authenticationManager.authenticate(any(Authentication.class))).thenAnswer(invocation -> invocation.getArgument(0));
        TestFilter filter = new TestFilter(authenticationManager, mock(ConfigurableJWTProcessor.class), environment(null, "/public/**"));
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getMethod()).thenReturn("GET");
        when(request.getRequestURI()).thenReturn("/context/private/resource");
        when(request.getHeader("Authorization")).thenReturn(null);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(authenticationManager).authenticate(any(Authentication.class));
        verify(chain).doFilter(request, response);
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    private OAuth2AutoLoginFilter filter() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "security.oauth2.identity_pool_url", ISSUER,
                "security.oauth2.client_id", CLIENT_ID
        )));
        return new OAuth2AutoLoginFilter(null, null, environment);
    }

    private StandardEnvironment environment(String groupsClaim, String publicUrls) {
        StandardEnvironment environment = new StandardEnvironment();
        java.util.HashMap<String, Object> properties = new java.util.HashMap<>();
        properties.put("security.oauth2.identity_pool_url", ISSUER);
        properties.put("security.oauth2.client_id", CLIENT_ID);
        if (groupsClaim != null) {
            properties.put("security.oauth2.groupsclaim", groupsClaim);
        }
        if (publicUrls != null) {
            properties.put(SecurityConfiguration.PUBLIC_URLS_PROPERTY, publicUrls);
        }
        environment.getPropertySources().addFirst(new MapPropertySource("test", properties));
        return environment;
    }

    private JWTClaimsSet claims(String subject, String issuer, String audience, List<String> groups) {
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .audience(audience)
                .subject(subject)
                .claim("token_use", "id");
        if (groups != null) {
            builder.claim("groups", groups);
        }
        return builder.build();
    }

    private HttpServletRequest request(String authorization) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn(authorization);
        return request;
    }

    private void assertRejected(TestFilter filter, HttpServletRequest request) throws Exception {
        try {
            filter.authenticate(request, mock(HttpServletResponse.class));
            fail("Expected invalid token claims to be rejected");
        } catch (PreAuthenticatedCredentialsNotFoundException expected) {
            assertNotNull(expected);
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }

    private JWTClaimsSet claimsWithAudience(String audience) {
        return new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(audience)
                .build();
    }

    private static class TestFilter extends OAuth2AutoLoginFilter {
        private TestFilter(AuthenticationManager manager, ConfigurableJWTProcessor<SimpleSecurityContext> processor,
                           StandardEnvironment environment) {
            super(manager, processor, environment);
        }

        private void authenticate(HttpServletRequest request, HttpServletResponse response) throws ServletException {
            successfulAuthentication(request, response, null);
        }
    }
}