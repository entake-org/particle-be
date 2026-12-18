package io.entake.particle.security.filter;

import io.entake.particle.exceptions.NotFoundException;
import io.entake.particle.exceptions.UnauthorizedException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;
import junit.framework.TestCase;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AbstractSecurityFilterTest extends TestCase {

    public void testContinuesFilterChainWhenNoExceptionOccurs() throws Exception {
        TestFilter filter = new TestFilter(null);
        ServletRequest request = mock(ServletRequest.class);
        ServletResponse response = mock(ServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertTrue(filter.called);
        verify(chain).doFilter(request, response);
    }

    public void testMapsUnauthorizedAccessDeniedAndNotFoundExceptionsToStatuses() throws Exception {
        assertHandled(new UnauthorizedException(), 401, "Unauthorized");
        assertHandled(new AccessDeniedException("denied"), 403, "denied");
        assertHandled(new NotFoundException("missing"), 404, "missing");
    }

    public void testPrincipalRequiresAuthenticationInSecurityContext() {
        SecurityContextHolder.clearContext();
        TestFilter filter = new TestFilter(null);
        try {
            filter.principal();
            fail("Expected a missing principal to be rejected");
        } catch (UnauthorizedException expected) {
            assertNotNull(expected);
        }

        Authentication authentication = mock(Authentication.class);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        try {
            assertSame(authentication, filter.principal());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void assertHandled(RuntimeException failure, int status, String message) throws Exception {
        TestFilter filter = new TestFilter(failure);
        HttpServletResponse response = mock(HttpServletResponse.class);
        StringWriter output = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(output));

        filter.doFilter(mock(ServletRequest.class), response, mock(FilterChain.class));

        verify(response).setStatus(status);
        assertTrue(output.toString().contains(message));
    }

    private static class TestFilter extends AbstractSecurityFilter {
        private final RuntimeException failure;
        private boolean called;

        private TestFilter(RuntimeException failure) {
            this.failure = failure;
        }

        @Override
        public void doFilterImpl(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) {
            called = true;
            if (failure != null) {
                throw failure;
            }
        }

        private Authentication principal() {
            return getPrincipal();
        }
    }
}