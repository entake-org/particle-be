package io.entake.particle.core.interceptor;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import junit.framework.TestCase;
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

    public void testWrapsListResponseInDataObject() throws Exception {
        HandlerMethod handler = new HandlerMethod(new ReturnTypes(), "listResponse");

        assertTrue(interceptor.preHandle(request, response, handler));
        outputStream.write("[\"item\"]".getBytes(StandardCharsets.UTF_8));
        interceptor.postHandle(request, response, handler, null);

        assertEquals("{\"data\":[\"item\"]}", body.toString(StandardCharsets.UTF_8));
    }

    public void testWrapsSetAndArrayResponsesInDataObject() throws Exception {
        ReturnTypes returnTypes = new ReturnTypes();
        HandlerMethod setHandler = new HandlerMethod(returnTypes, "setResponse");

        interceptor.preHandle(request, response, setHandler);
        outputStream.write("[]".getBytes(StandardCharsets.UTF_8));
        interceptor.postHandle(request, response, setHandler, null);
        assertEquals("{\"data\":[]}", body.toString(StandardCharsets.UTF_8));

        body.reset();
        HandlerMethod arrayHandler = new HandlerMethod(returnTypes, "arrayResponse");
        interceptor.preHandle(request, response, arrayHandler);
        outputStream.write("[]".getBytes(StandardCharsets.UTF_8));
        interceptor.postHandle(request, response, arrayHandler, null);
        assertEquals("{\"data\":[]}", body.toString(StandardCharsets.UTF_8));
    }

    public void testDoesNotWrapUnmatchedHandlerOrConcreteCollectionType() throws Exception {
        HandlerMethod handler = new HandlerMethod(new ReturnTypes(), "concreteListResponse");

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertTrue(interceptor.preHandle(request, response, handler));
        interceptor.postHandle(request, response, handler, null);

        assertEquals("", body.toString(StandardCharsets.UTF_8));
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
    }
}