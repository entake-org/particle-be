package io.entake.particle.core.advice;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Wraps JSON responses from legacy List, Set, and array controller return types to mitigate JSON hijacking.
 *
 * The response body is wrapped in a "data" object after controller execution and before JSON serialization.
 *
 * @author Mike Ringrose
 * @author Nick DiMola
 *
 * https://www.owasp.org/index.php/AJAX_Security_Cheat_Sheet#Always_return_JSON_with_an_Object_on_the_outside
 * https://docs.spring.io/spring/docs/current/spring-framework-reference/htmlsingle/#mvc-ann-controller-advice
 * http://blog.codeleak.pl/2013/11/controlleradvice-improvements-in-spring.html
 * http://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/mvc/method/annotation/ResponseBodyAdvice.html
 */
@Slf4j
@ControllerAdvice
public class JsonHijackingResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return requiresJsonFix(returnType.getParameterType());
    }

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request,
            ServerHttpResponse response
    ) {
        if (!isJsonContentType(selectedContentType)) {
            return body;
        }

        log.trace("Wrapping JSON collection response in data object.");
        return Collections.singletonMap("data", body);
    }

    private boolean isJsonContentType(MediaType contentType) {
        if (contentType == null || !"application".equalsIgnoreCase(contentType.getType())) {
            return false;
        }

        String subtype = contentType.getSubtype();
        return "json".equalsIgnoreCase(subtype) || subtype.toLowerCase(Locale.ROOT).endsWith("+json");
    }

    /**
     * Checks whether a controller return type was handled by the legacy response wrapper.
     *
     * @param returnTypeClass the controller method's declared return type
     * @return true if the return type is a List, Set, or Array.
     */
    private boolean requiresJsonFix(Class<?> returnTypeClass) {
        return returnTypeClass.equals(List.class) || returnTypeClass.equals(Set.class) || returnTypeClass.isArray();
    }
}
