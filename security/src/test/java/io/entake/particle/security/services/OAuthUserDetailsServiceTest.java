package io.entake.particle.security.services;

import io.entake.particle.security.models.OAuthUserDetails;
import junit.framework.TestCase;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class OAuthUserDetailsServiceTest extends TestCase {

    public void testRequestsUserInfoWithBearerIdToken() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        Environment environment = mock(Environment.class);
        when(environment.getRequiredProperty("security.oauth2.identity_pool_url")).thenReturn("https://identity.example.com");
        when(restTemplate.getForObject("https://identity.example.com/.well-known/openid-configuration", Map.class))
                .thenReturn(Map.of("userinfo_endpoint", "https://identity.example.com/userinfo"));
        OAuthUserDetails expected = new OAuthUserDetails();
        expected.setName("Jane Doe");
        expected.setEmail("jane@example.com");
        when(restTemplate.exchange(any(RequestEntity.class), eq(OAuthUserDetails.class))).thenReturn(ResponseEntity.ok(expected));
        setAuthentication("id-token");

        try {
            OAuthUserDetails result = new OAuthUserDetailsService(restTemplate, environment).getUserDetails();

            assertSame(expected, result);
            org.mockito.ArgumentCaptor<RequestEntity> request = org.mockito.ArgumentCaptor.forClass(RequestEntity.class);
            verify(restTemplate).exchange(request.capture(), eq(OAuthUserDetails.class));
            assertEquals("Bearer id-token", request.getValue().getHeaders().getFirst(HttpHeaders.AUTHORIZATION));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    public void testReturnsNullWhenProviderHasNoConfiguration() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        Environment environment = mock(Environment.class);
        when(environment.getRequiredProperty("security.oauth2.identity_pool_url")).thenReturn("https://identity.example.com");
        when(restTemplate.getForObject(any(String.class), eq(Map.class))).thenReturn(null);
        setAuthentication("id-token");

        try {
            assertNull(new OAuthUserDetailsService(restTemplate, environment).getUserDetails());
            verify(restTemplate, never()).exchange(any(RequestEntity.class), eq(OAuthUserDetails.class));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    public void testReturnsNullForInvalidUserInfoUri() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        Environment environment = mock(Environment.class);
        when(environment.getRequiredProperty("security.oauth2.identity_pool_url")).thenReturn("https://identity.example.com");
        when(restTemplate.getForObject(any(String.class), eq(Map.class)))
                .thenReturn(Map.of("userinfo_endpoint", "http://[invalid"));
        setAuthentication("id-token");

        try {
            assertNull(new OAuthUserDetailsService(restTemplate, environment).getUserDetails());
            verify(restTemplate, never()).exchange(any(RequestEntity.class), eq(OAuthUserDetails.class));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void setAuthentication(String token) {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken("user", "password");
        authentication.setDetails(token);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}