package io.entake.particle.security.services;

import io.entake.particle.security.models.OAuthUserDetails;
import junit.framework.TestCase;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class OAuthUserDetailsServiceTest extends TestCase {

    public void testRequestsUserInfoWithBearerIdToken() {
        RestClient restClient = mock(RestClient.class);
        RestClient.RequestHeadersUriSpec<?> request = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestHeadersSpec<?> headers = mock(RestClient.RequestHeadersSpec.class);
        RestClient.ResponseSpec response = mock(RestClient.ResponseSpec.class);
        Environment environment = mock(Environment.class);
        when(environment.getRequiredProperty("security.oauth2.identity_pool_url")).thenReturn("https://identity.example.com");
        doReturn(request).when(restClient).get();
        doReturn(headers).when(request).uri(any(String.class));
        doReturn(headers).when(request).uri(any(URI.class));
        doReturn(headers).when(headers).header(eq(HttpHeaders.AUTHORIZATION), any(String[].class));
        doReturn(response).when(headers).retrieve();
        when(response.body(Map.class)).thenReturn(Map.of("userinfo_endpoint", "https://identity.example.com/userinfo"));
        OAuthUserDetails expected = new OAuthUserDetails();
        expected.setName("Jane Doe");
        expected.setEmail("jane@example.com");
        when(response.body(OAuthUserDetails.class)).thenReturn(expected);
        setAuthentication("id-token");

        try {
            OAuthUserDetails result = new OAuthUserDetailsService(restClient, environment).getUserDetails();

            assertSame(expected, result);
            verify(restClient, times(2)).get();
            verify(headers).header(HttpHeaders.AUTHORIZATION, "Bearer id-token");
            verify(request).uri("https://identity.example.com/.well-known/openid-configuration");
            verify(request).uri(URI.create("https://identity.example.com/userinfo"));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    public void testReturnsNullWhenProviderHasNoConfiguration() {
        RestClient restClient = mock(RestClient.class);
        RestClient.RequestHeadersUriSpec<?> request = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestHeadersSpec<?> headers = mock(RestClient.RequestHeadersSpec.class);
        RestClient.ResponseSpec response = mock(RestClient.ResponseSpec.class);
        Environment environment = mock(Environment.class);
        when(environment.getRequiredProperty("security.oauth2.identity_pool_url")).thenReturn("https://identity.example.com");
        doReturn(request).when(restClient).get();
        doReturn(headers).when(request).uri(any(String.class));
        doReturn(response).when(headers).retrieve();
        when(response.body(Map.class)).thenReturn(null);
        setAuthentication("id-token");

        try {
            assertNull(new OAuthUserDetailsService(restClient, environment).getUserDetails());
            verify(restClient).get();
            verify(response, never()).body(OAuthUserDetails.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    public void testReturnsNullForInvalidUserInfoUri() {
        RestClient restClient = mock(RestClient.class);
        RestClient.RequestHeadersUriSpec<?> request = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestHeadersSpec<?> headers = mock(RestClient.RequestHeadersSpec.class);
        RestClient.ResponseSpec response = mock(RestClient.ResponseSpec.class);
        Environment environment = mock(Environment.class);
        when(environment.getRequiredProperty("security.oauth2.identity_pool_url")).thenReturn("https://identity.example.com");
        doReturn(request).when(restClient).get();
        doReturn(headers).when(request).uri(any(String.class));
        doReturn(response).when(headers).retrieve();
        when(response.body(Map.class)).thenReturn(Map.of("userinfo_endpoint", "http://[invalid"));
        setAuthentication("id-token");

        try {
            assertNull(new OAuthUserDetailsService(restClient, environment).getUserDetails());
            verify(restClient).get();
            verify(response, never()).body(OAuthUserDetails.class);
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