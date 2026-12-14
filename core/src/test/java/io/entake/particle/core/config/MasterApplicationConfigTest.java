package io.entake.particle.core.config;

import io.entake.particle.core.interceptor.JsonHijackingInterceptor;
import jakarta.servlet.MultipartConfigElement;
import junit.framework.TestCase;
import org.modelmapper.ModelMapper;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class MasterApplicationConfigTest extends TestCase {

    public void testCreatesMultipartAndJacksonBeans() {
        MasterApplicationConfig configuration = new MasterApplicationConfig();

        MultipartConfigElement multipartConfig = configuration.multipartConfigElement();
        JsonMapper jsonMapper = configuration.objectMapper();
        JacksonJsonHttpMessageConverter converter = configuration.mappingJackson2HttpMessageConverter(jsonMapper);

        assertNotNull(multipartConfig);
        assertNotNull(converter);
    }

    public void testSerializesAndDeserializesLocalDateTimeInUtc() throws Exception {
        JsonMapper jsonMapper = new MasterApplicationConfig().objectMapper();
        LocalDateTime timestamp = LocalDateTime.of(2026, 12, 8, 12, 30);

        assertEquals("\"2026-12-08T12:30:00Z\"", jsonMapper.writeValueAsString(timestamp));
        assertEquals(timestamp, jsonMapper.readValue("\"2026-12-08T14:30:00+02:00\"", LocalDateTime.class));
        assertEquals(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(1000), java.time.ZoneOffset.UTC),
                jsonMapper.readValue("\"1000\"", LocalDateTime.class));
        assertNull(jsonMapper.readValue("\"\"", LocalDateTime.class));
    }

    @SuppressWarnings("removal")
    public void testRestTemplateUsesProvidedJacksonConverter() {
        MasterApplicationConfig configuration = new MasterApplicationConfig();
        JacksonJsonHttpMessageConverter converter = configuration.mappingJackson2HttpMessageConverter(configuration.objectMapper());

        RestTemplate restTemplate = configuration.restTemplate(converter);

        assertTrue(restTemplate.getMessageConverters().contains(converter));
    }

    public void testRestClientCanBeCreatedWithoutRestTemplate() throws Exception {
        MasterApplicationConfig configuration = new MasterApplicationConfig();
        JacksonJsonHttpMessageConverter converter = configuration.mappingJackson2HttpMessageConverter(configuration.objectMapper());

        RestClient restClient = configuration.restClient(converter);

        assertNotNull(restClient);
        assertEquals(JacksonJsonHttpMessageConverter.class,
                MasterApplicationConfig.class.getMethod("restClient", JacksonJsonHttpMessageConverter.class).getParameterTypes()[0]);
    }

    public void testRestTemplateBeanIsDeprecated() throws Exception {
        assertNotNull(MasterApplicationConfig.class
                .getMethod("restTemplate", JacksonJsonHttpMessageConverter.class)
                .getAnnotation(Deprecated.class));
    }

    public void testModelMapperUsesStrictMatching() {
        ModelMapper mapper = new MasterApplicationConfig().modelMapper();

        assertNotNull(mapper);
        assertEquals(org.modelmapper.convention.MatchingStrategies.STRICT, mapper.getConfiguration().getMatchingStrategy());
    }

    public void testRegistersJsonHijackingAndConfiguredInterceptors() throws Exception {
        JsonHijackingInterceptor jsonHijackingInterceptor = mock(JsonHijackingInterceptor.class);
        HandlerInterceptor interceptor = mock(HandlerInterceptor.class);
        MasterApplicationConfig configuration = new MasterApplicationConfig() {
            @Override
            protected List<HandlerInterceptor> getInterceptors() {
                return List.of(interceptor);
            }
        };
        Field interceptorField = MasterApplicationConfig.class.getDeclaredField("jsonHijackingInterceptor");
        interceptorField.setAccessible(true);
        interceptorField.set(configuration, jsonHijackingInterceptor);
        InterceptorRegistry registry = mock(InterceptorRegistry.class);

        configuration.addInterceptors(registry);

        verify(registry).addInterceptor(jsonHijackingInterceptor);
        verify(registry).addInterceptor(interceptor);
    }
}