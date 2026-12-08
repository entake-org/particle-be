package io.entake.particle.exceptions.model;

import io.entake.particle.exceptions.controller.GlobalRestErrorController;
import jakarta.servlet.http.HttpServletResponse;
import junit.framework.TestCase;
import org.springframework.boot.webmvc.error.ErrorAttributes;
import org.springframework.web.context.request.WebRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Map;

public class JsonResponseDTOTest extends TestCase {

    public void testDefaultConstructorInitializesTimestampInUtc() {
        LocalDateTime before = LocalDateTime.now(ZoneOffset.UTC);

        JsonResponseDTO dto = new JsonResponseDTO();

        LocalDateTime after = LocalDateTime.now(ZoneOffset.UTC);
        assertFalse(dto.getTimestamp().isBefore(before));
        assertFalse(dto.getTimestamp().isAfter(after));
    }

    public void testMessageConstructorInitializesTimestampInUtc() {
        LocalDateTime before = LocalDateTime.now(ZoneOffset.UTC);

        JsonResponseDTO dto = new JsonResponseDTO("message");

        LocalDateTime after = LocalDateTime.now(ZoneOffset.UTC);
        assertEquals("message", dto.getMessage());
        assertFalse(dto.getTimestamp().isBefore(before));
        assertFalse(dto.getTimestamp().isAfter(after));
    }

    public void testTimestampCanBeSetAsLocalDateTime() {
        LocalDateTime timestamp = LocalDateTime.of(2026, 12, 8, 12, 4);
        JsonResponseDTO dto = new JsonResponseDTO();

        dto.setTimestamp(timestamp);

        assertEquals(timestamp, dto.getTimestamp());
    }

    public void testFormattedTimestampUsesUtcValueAndExpectedFormat() {
        JsonResponseDTO dto = new JsonResponseDTO();
        dto.setTimestamp(LocalDateTime.of(2026, 12, 8, 13, 4, 5));

        assertEquals("12/08/2026 01:04:05 PM", dto.getFormattedTimestamp());
    }

    public void testFormattedTimestampIsNullWhenTimestampIsNull() {
        JsonResponseDTO dto = new JsonResponseDTO();
        dto.setTimestamp(null);

        assertNull(dto.getFormattedTimestamp());
    }

    public void testFormattedTimestampIsIncludedInJacksonOutput() throws Exception {
        JsonResponseDTO dto = new JsonResponseDTO();
        dto.setTimestamp(LocalDateTime.of(2026, 12, 8, 13, 4, 5));
        SimpleModule localDateTimeModule = new SimpleModule();
        localDateTimeModule.addSerializer(LocalDateTime.class, new ValueSerializer<>() {
            @Override
            public void serialize(LocalDateTime value, JsonGenerator generator, SerializationContext context)
                    throws JacksonException {
                generator.writeString(value.toString());
            }
        });
        JsonMapper objectMapper = JsonMapper.builder().addModule(localDateTimeModule).build();

        String json = objectMapper.writeValueAsString(dto);

        assertTrue(json.contains("\"formattedTimestamp\":\"12/08/2026 01:04:05 PM\""));
    }

    public void testErrorControllerConvertsDateTimestampToUtc() {
        Date timestamp = Date.from(java.time.Instant.parse("2026-12-08T12:04:00Z"));
        ErrorAttributes errorAttributes = (ErrorAttributes) Proxy.newProxyInstance(
                ErrorAttributes.class.getClassLoader(),
                new Class<?>[]{ErrorAttributes.class},
                (proxy, method, args) -> method.getName().equals("getErrorAttributes")
                        ? Map.of("timestamp", timestamp, "error", "error", "message", "message")
                        : null);
        WebRequest webRequest = (WebRequest) Proxy.newProxyInstance(
                WebRequest.class.getClassLoader(), new Class<?>[]{WebRequest.class}, (proxy, method, args) -> null);
        HttpServletResponse response = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> method.getName().equals("getStatus") ? 500 : null);
        GlobalRestErrorController controller = new GlobalRestErrorController(errorAttributes);

        JsonResponseDTO dto = controller.error(null, webRequest, response);

        assertEquals(LocalDateTime.of(2026, 12, 8, 12, 4), dto.getTimestamp());
    }
}