package io.entake.particle.core.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import junit.framework.TestCase;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

public class CacheControlFilterTest extends TestCase {

    public void testConvertsConfiguredMinutesToSecondsAndOmitsPragma() throws Exception {
        Map<String, String> headers = runFilter("GET", "/api/public/items", Map.of(), Map.of(
                "cacheable.uris", "/api/public/{resource}",
                "cacheable.max.age", "10"));

        assertEquals("private, max-age=600", headers.get("Cache-Control"));
        assertFalse(headers.containsKey("Pragma"));
    }

    public void testDefaultAgeIsOneDayInSeconds() throws Exception {
        Map<String, String> headers = runFilter("GET", "/api/public/items", Map.of(), Map.of(
                "cacheable.uris", "/api/public/{resource}"));

        assertEquals("private, max-age=86400", headers.get("Cache-Control"));
    }

    public void testHeadRequestCanUsePrivateCaching() throws Exception {
        Map<String, String> headers = runFilter("HEAD", "/api/public/items", Map.of(), Map.of(
                "cacheable.uris", "/api/public/{resource}"));

        assertEquals("private, max-age=86400", headers.get("Cache-Control"));
    }

    public void testMissingUriAllowlistUsesNoStore() throws Exception {
        Map<String, String> headers = runFilter("GET", "/api/public/items", Map.of(), Map.of());

        assertEquals("no-store", headers.get("Cache-Control"));
    }

    public void testUnmatchedUriUsesNoStore() throws Exception {
        Map<String, String> headers = runFilter("GET", "/api/private/items", Map.of(), Map.of(
                "cacheable.uris", "/api/public/{resource}"));

        assertEquals("no-store", headers.get("Cache-Control"));
    }

    public void testMutatingMethodUsesNoStore() throws Exception {
        Map<String, String> headers = runFilter("POST", "/api/public/items", Map.of(), Map.of(
                "cacheable.uris", "/api/public/{resource}"));

        assertEquals("no-store", headers.get("Cache-Control"));
    }

    public void testAuthorizationHeaderPreventsCaching() throws Exception {
        Map<String, String> headers = runFilter("GET", "/api/public/items", Map.of("Authorization", "Bearer token"), Map.of(
                "cacheable.uris", "/api/public/{resource}"));

        assertEquals("no-store", headers.get("Cache-Control"));
    }

    public void testCookiePreventsCaching() throws Exception {
        Map<String, String> headers = runFilter("GET", "/api/public/items", Map.of("Cookie", "session=secret"), Map.of(
                "cacheable.uris", "/api/public/{resource}"));

        assertEquals("no-store", headers.get("Cache-Control"));
    }

    public void testAuthenticatedPrincipalPreventsCaching() throws Exception {
        Map<String, String> headers = runFilter("GET", "/api/public/items", Map.of("principal", "authenticated"), Map.of(
                "cacheable.uris", "/api/public/{resource}"));

        assertEquals("no-store", headers.get("Cache-Control"));
    }

    public void testMalformedAgeIsRejected() throws Exception {
        assertInvalidAge("not-a-number");
    }

    public void testNegativeAgeIsRejected() throws Exception {
        assertInvalidAge("-1");
    }

    public void testAgeThatOverflowsSecondsIsRejected() throws Exception {
        assertInvalidAge(Long.toString(Long.MAX_VALUE));
    }

    private void assertInvalidAge(String age) throws Exception {
        try {
            runFilter("GET", "/api/public/items", Map.of(), Map.of(
                    "cacheable.uris", "/api/public/{resource}",
                    "cacheable.max.age", age));
            fail("Expected an invalid cache age to be rejected: " + age);
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("cacheable.max.age"));
        }
    }

    private Map<String, String> runFilter(String method, String requestUri, Map<String, String> requestHeaders,
                                          Map<String, String> properties) throws Exception {
        CacheControlFilter filter = new CacheControlFilter();
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", new HashMap<>(properties)));
        Field environmentField = CacheControlFilter.class.getDeclaredField("environment");
        environmentField.setAccessible(true);
        environmentField.set(filter, environment);

        Map<String, String> responseHeaders = new HashMap<>();
        HttpServletRequest request = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, invokedMethod, arguments) -> switch (invokedMethod.getName()) {
                    case "getMethod" -> method;
                    case "getRequestURI" -> requestUri;
                    case "getHeader" -> requestHeaders.get(arguments[0]);
                    case "getUserPrincipal" -> requestHeaders.containsKey("principal")
                            ? (Principal) () -> requestHeaders.get("principal") : null;
                    default -> null;
                });
        HttpServletResponse response = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, invokedMethod, arguments) -> {
                    if (invokedMethod.getName().equals("setHeader")) {
                        responseHeaders.put((String) arguments[0], (String) arguments[1]);
                    }
                    return null;
                });
        FilterChain filterChain = (ServletRequest servletRequest, ServletResponse servletResponse) -> {
        };

        filter.doFilter(request, response, filterChain);
        return responseHeaders;
    }
}