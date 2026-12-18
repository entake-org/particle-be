package io.entake.particle.core.services.impl;

import junit.framework.TestCase;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class ReferenceVariablesServiceImplTest extends TestCase {

    public void testMissingPairDelimiterParsesSingleReference() {
        ReferenceVariablesServiceImpl service = service(Map.of(
                "delimiter.keyValue", "==",
                "reference.status", "active==Active"));

        assertEquals(Map.of("active", "Active"), service.getReferences("reference.status"));
    }

    public void testMissingKeyValueDelimiterReturnsNoReferences() {
        ReferenceVariablesServiceImpl service = service(Map.of(
                "delimiter.pair", "||",
                "reference.status", "active==Active"));

        assertTrue(service.getReferences("reference.status").isEmpty());
    }

    public void testMultiCharacterDelimitersAreLiteralAndPreserveOtherCharacters() {
        ReferenceVariablesServiceImpl service = service(Map.of(
                "delimiter.pair", "||",
                "delimiter.keyValue", "==",
                "reference.values", "url==https://example.test/path?a=b||status==active|pending"));

        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("url", "https://example.test/path?a=b");
        expected.put("status", "active|pending");
        assertEquals(expected, service.getReferences("reference.values"));
    }

    private ReferenceVariablesServiceImpl service(Map<String, String> properties) {
        StandardEnvironment environment = new StandardEnvironment();
        Map<String, Object> propertySource = new HashMap<>(properties);
        environment.getPropertySources().addFirst(new MapPropertySource("test", propertySource));
        return new ReferenceVariablesServiceImpl(environment);
    }
}