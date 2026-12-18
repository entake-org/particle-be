package io.entake.particle.security.filter;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import junit.framework.TestCase;

import java.security.Principal;
import java.util.Collections;
import java.util.Enumeration;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AutoLoginFilterTest extends TestCase {

    public void testLogsRequestDetailsWithAttributesHeadersAndCookies() {
        TestFilter filter = new TestFilter();
        HttpServletRequest request = mock(HttpServletRequest.class);
        Principal principal = mock(Principal.class);
        Cookie cookie = mock(Cookie.class);
        when(request.getMethod()).thenReturn("GET");
        when(request.getAuthType()).thenReturn("Bearer");
        when(request.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn("user");
        when(request.getAttributeNames()).thenReturn(enumeration("traceId"));
        when(request.getAttribute("traceId")).thenReturn("trace-1");
        when(request.getHeaderNames()).thenReturn(enumeration("Accept"));
        when(request.getHeader("Accept")).thenReturn("application/json");
        when(request.getCookies()).thenReturn(new Cookie[]{cookie});

        filter.log(request);

        verify(request).getMethod();
        verify(request, atLeastOnce()).getUserPrincipal();
        verify(principal).getName();
        verify(request, atLeastOnce()).getAuthType();
        verify(request).getAttributeNames();
        verify(request).getAttribute("traceId");
        verify(request).getHeaderNames();
        verify(request).getHeader("Accept");
        verify(request, atLeastOnce()).getCookies();
        verify(cookie).getDomain();
        verify(cookie).getName();
        verify(cookie).getValue();
        verify(cookie).getPath();
    }

    public void testLogsMissingPrincipalAndNoCookies() {
        TestFilter filter = new TestFilter();
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getAttributeNames()).thenReturn(Collections.emptyEnumeration());
        when(request.getHeaderNames()).thenReturn(Collections.emptyEnumeration());
        when(request.getCookies()).thenReturn(null);

        filter.log(request);

        verify(request).getUserPrincipal();
        verify(request).getAuthType();
        verify(request).getAttributeNames();
        verify(request).getHeaderNames();
        verify(request).getCookies();
        verify(request, never()).getAttribute(anyString());
        verify(request, never()).getHeader(anyString());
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