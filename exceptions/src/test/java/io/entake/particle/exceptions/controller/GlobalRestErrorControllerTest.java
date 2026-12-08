package io.entake.particle.exceptions.controller;

import io.entake.particle.exceptions.model.JsonResponseDTO;
import jakarta.servlet.http.HttpServletResponse;
import junit.framework.TestCase;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.webmvc.error.ErrorAttributes;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class GlobalRestErrorControllerTest extends TestCase {

    public void testMapsErrorAttributesAndStatusIntoJsonResponse() {
        ErrorAttributes errorAttributes = mock(ErrorAttributes.class);
        WebRequest webRequest = mock(WebRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        Date timestamp = Date.from(LocalDateTime.of(2026, 12, 8, 10, 30).toInstant(ZoneOffset.UTC));
        when(errorAttributes.getErrorAttributes(any(WebRequest.class), any(ErrorAttributeOptions.class)))
                .thenReturn(Map.of("error", "Not Found", "message", "missing", "timestamp", timestamp));
        when(response.getStatus()).thenReturn(404);

        JsonResponseDTO result = new GlobalRestErrorController(errorAttributes).error(null, webRequest, response);

        assertEquals(Integer.valueOf(404), result.getStatus());
        assertEquals("Not Found", result.getError());
        assertEquals("missing", result.getMessage());
        assertEquals(LocalDateTime.of(2026, 12, 8, 10, 30), result.getTimestamp());
    }

    public void testMissingTimestampRemainsNull() {
        ErrorAttributes errorAttributes = mock(ErrorAttributes.class);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("error", "error");
        attributes.put("message", "message");
        when(errorAttributes.getErrorAttributes(any(WebRequest.class), any(ErrorAttributeOptions.class))).thenReturn(attributes);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(response.getStatus()).thenReturn(500);

        JsonResponseDTO result = new GlobalRestErrorController(errorAttributes).error(null, mock(WebRequest.class), response);

        assertNull(result.getTimestamp());
    }
}