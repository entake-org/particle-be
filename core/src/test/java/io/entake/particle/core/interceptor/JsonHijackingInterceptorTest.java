package io.entake.particle.core.interceptor;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import junit.framework.TestCase;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.HandlerMethod;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class JsonHijackingInterceptorTest extends TestCase {

    private final JsonHijackingInterceptor interceptor = new JsonHijackingInterceptor();
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final ByteArrayOutputStream body = new ByteArrayOutputStream();
    private final ServletOutputStream outputStream = new ServletOutputStream() {
        @Override
        public void write(int value) {
            body.write(value);
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public void setWriteListener(WriteListener writeListener) {
        }
    };

    @Override
    protected void setUp() throws Exception {
        when(response.getOutputStream()).thenReturn(outputStream);
    }

    public void testWrapsCollectionAndArrayReturnTypes() throws Exception {
        assertWrapped("listResponse", "[\"item\"]");
        assertWrapped("setResponse", "[]");
        assertWrapped("arrayResponse", "[]");
        assertWrapped("concreteListResponse", "[]");
        assertWrapped("collectionResponse", "[]");
        assertWrapped("iterableResponse", "[]");
        assertWrapped("genericArrayResponse", "[]");
    }

    public void testWrapsHttpEntityCollectionAndArrayBodies() throws Exception {
        assertWrapped("httpEntityListResponse", "[]");
        assertWrapped("responseEntityListResponse", "[]");
        assertWrapped("responseEntityArrayResponse", "[]");
        assertWrapped("responseEntityWildcardListResponse", "[]");
    }

    public void testLeavesNonArrayAndUnmatchedHandlersUnchanged() throws Exception {
        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertEquals("", body.toString(StandardCharsets.UTF_8));
        assertUnwrapped("scalarResponse", "\"item\"");
        assertUnwrapped("scalarResponseEntity", "\"item\"");
        assertUnwrapped("unknownResponseEntity", "\"item\"");
        assertUnwrapped("rawResponseEntity", "[]");
    }

    public static class ReturnTypes {

        public List<String> listResponse() {
            return List.of();
        }

        public Set<String> setResponse() {
            return Set.of();
        }

        public String[] arrayResponse() {
            return new String[0];
        }

        public ArrayList<String> concreteListResponse() {
            return new ArrayList<>();
        }

        public Collection<String> collectionResponse() {
            return List.of();
        }

        public Iterable<String> iterableResponse() {
            return List.of();
        }

        public <T> T[] genericArrayResponse() {
            return null;
        }

        public HttpEntity<List<String>> httpEntityListResponse() {
            return new HttpEntity<>(List.of());
        }

        public ResponseEntity<List<String>> responseEntityListResponse() {
            return ResponseEntity.ok(List.of());
        }

        public ResponseEntity<String[]> responseEntityArrayResponse() {
            return ResponseEntity.ok(new String[0]);
        }

        public ResponseEntity<? extends List<String>> responseEntityWildcardListResponse() {
            return ResponseEntity.ok(List.of());
        }

        public ResponseEntity<String> scalarResponseEntity() {
            return ResponseEntity.ok("item");
        }

        public ResponseEntity<?> unknownResponseEntity() {
            return ResponseEntity.ok("item");
        }

        @SuppressWarnings("rawtypes")
        public ResponseEntity rawResponseEntity() {
            return ResponseEntity.ok(List.of());
        }

        public String scalarResponse() {
            return "item";
        }
    }

    private void assertWrapped(String methodName, String payload) throws Exception {
        body.reset();
        HandlerMethod handler = new HandlerMethod(new ReturnTypes(), methodName);

        assertTrue(interceptor.preHandle(request, response, handler));
        outputStream.write(payload.getBytes(StandardCharsets.UTF_8));
        interceptor.postHandle(request, response, handler, null);

        assertEquals("{\"data\":" + payload + "}", body.toString(StandardCharsets.UTF_8));
    }

    private void assertUnwrapped(String methodName, String payload) throws Exception {
        body.reset();
        HandlerMethod handler = new HandlerMethod(new ReturnTypes(), methodName);

        assertTrue(interceptor.preHandle(request, response, handler));
        outputStream.write(payload.getBytes(StandardCharsets.UTF_8));
        interceptor.postHandle(request, response, handler, null);

        assertEquals(payload, body.toString(StandardCharsets.UTF_8));
    }
}