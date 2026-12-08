package io.entake.particle.core.advice;

import junit.framework.TestCase;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class JsonHijackingResponseBodyAdviceTest extends TestCase {

    private final JsonHijackingResponseBodyAdvice advice = new JsonHijackingResponseBodyAdvice();

    public void testWrapsLegacyListSetAndArrayReturnTypes() throws Exception {
        assertTrue(advice.supports(returnType("listResponse"), JacksonJsonHttpMessageConverter.class));
        assertTrue(advice.supports(returnType("setResponse"), JacksonJsonHttpMessageConverter.class));
        assertTrue(advice.supports(returnType("arrayResponse"), JacksonJsonHttpMessageConverter.class));
    }

    public void testLeavesConcreteCollectionReturnTypesUnchangedForCompatibility() throws Exception {
        assertFalse(advice.supports(returnType("concreteListResponse"), JacksonJsonHttpMessageConverter.class));
    }

    public void testWrapsJsonBodyUsingExistingDataEnvelope() throws Exception {
        List<String> body = List.of("item");

        Object wrapped = transform("listResponse", body, MediaType.APPLICATION_JSON);

        assertEquals(Map.of("data", body), wrapped);
    }

    public void testWrapsJsonVendorMediaType() throws Exception {
        List<String> body = List.of("item");

        Object wrapped = transform("listResponse", body, MediaType.parseMediaType("application/vnd.example+json"));

        assertEquals(Map.of("data", body), wrapped);
    }

    public void testDoesNotWrapNonJsonResponse() throws Exception {
        List<String> body = List.of("item");

        Object result = transform("listResponse", body, MediaType.APPLICATION_XML);

        assertSame(body, result);
    }

    public void testWrapsNullJsonBodyWithoutRejectingNullValue() throws Exception {
        Object wrapped = transform("listResponse", null, MediaType.APPLICATION_JSON);

        assertTrue(((Map<?, ?>) wrapped).containsKey("data"));
        assertNull(((Map<?, ?>) wrapped).get("data"));
    }


    private Object transform(String methodName, Object body, MediaType mediaType) throws Exception {
        return advice.beforeBodyWrite(body, returnType(methodName), mediaType,
                JacksonJsonHttpMessageConverter.class, null, null);
    }

    private MethodParameter returnType(String methodName) throws Exception {
        return new MethodParameter(ReturnTypes.class.getMethod(methodName), -1);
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