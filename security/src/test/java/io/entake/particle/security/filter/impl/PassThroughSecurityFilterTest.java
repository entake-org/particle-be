package io.entake.particle.security.filter.impl;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import junit.framework.TestCase;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.mockito.Mockito.mock;

public class PassThroughSecurityFilterTest extends TestCase {

    public void testCreatesFixedUserCredentialsAndRole() throws Exception {
        TestFilter filter = new TestFilter(mock(AuthenticationManager.class));
        HttpServletRequest request = mock(HttpServletRequest.class);

        assertEquals("user", filter.principal(request));
        assertEquals("password", filter.credentials(request));
        filter.authenticate(request, mock(HttpServletResponse.class));

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertEquals("user", authentication.getPrincipal());
        assertTrue(authentication.getAuthorities().stream().anyMatch(authority -> "ROLE_USER".equals(authority.getAuthority())));
        SecurityContextHolder.clearContext();
    }

    private static class TestFilter extends PassThroughSecurityFilter {
        private TestFilter(AuthenticationManager authenticationManager) {
            super(authenticationManager);
        }

        private Object principal(HttpServletRequest request) {
            return getPreAuthenticatedPrincipal(request);
        }

        private Object credentials(HttpServletRequest request) {
            return getPreAuthenticatedCredentials(request);
        }

        private void authenticate(HttpServletRequest request, HttpServletResponse response) throws Exception {
            successfulAuthentication(request, response, null);
        }
    }
}