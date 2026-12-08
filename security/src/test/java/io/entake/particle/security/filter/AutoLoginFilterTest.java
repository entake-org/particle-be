package io.entake.particle.security.filter;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import junit.framework.TestCase;

import java.util.Collections;
import java.util.Enumeration;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AutoLoginFilterTest extends TestCase {

    public void testLogsRequestDetailsWithAttributesHeadersAndCookies() {
        TestFilter filter = new TestFilter();
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getMethod()).thenReturn("GET");
        when(request.getAuthType()).thenReturn("Bearer");
        when(request.getUserPrincipal()).thenReturn(() -> "user");
        when(request.getAttributeNames()).thenReturn(enumeration("traceId"));
        when(request.getAttribute("traceId")).thenReturn("trace-1");
        when(request.getHeaderNames()).thenReturn(enumeration("Accept"));
        when(request.getHeader("Accept")).thenReturn("application/json");
        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie("session", "secret")});

        filter.log(request);
    }

    public void testLogsMissingPrincipalAndNoCookies() {
        TestFilter filter = new TestFilter();
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getAttributeNames()).thenReturn(Collections.emptyEnumeration());
        when(request.getHeaderNames()).thenReturn(Collections.emptyEnumeration());
        when(request.getCookies()).thenReturn(null);

        filter.log(request);
    }

    private Enumeration<String> enumeration(String value) {
        return Collections.enumeration(Collections.singleton(value));
    }

    private static class TestFilter extends AutoLoginFilter {
        @Override
        protected Object getPreAuthenticatedCredentials(HttpServletRequest request) {
            return "password";
        }

        @Override
        protected Object getPreAuthenticatedPrincipal(HttpServletRequest request) {
            return "user";
        }

        private void log(HttpServletRequest request) {
            logRequestDetails(request);
        }
    }
}