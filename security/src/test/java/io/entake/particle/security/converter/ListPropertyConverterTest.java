package io.entake.particle.security.converter;

import junit.framework.TestCase;

import java.util.List;

public class ListPropertyConverterTest extends TestCase {

    public void testSplitsCommaSeparatedValuesAndTrimsWhitespace() {
        assertEquals(List.of("/api/public/**", "/health", "/metrics"),
                new ListPropertyConverter().convert(" /api/public/**, /health ,/metrics "));
    }
}