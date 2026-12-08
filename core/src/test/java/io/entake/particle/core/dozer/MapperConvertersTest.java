package io.entake.particle.core.dozer;

import junit.framework.TestCase;
import org.modelmapper.spi.MappingContext;

import java.lang.reflect.Proxy;

public class MapperConvertersTest extends TestCase {

    public void testStringBooleanRecognizesExplicitYesAndNoValuesCaseInsensitively() {
        assertEquals(Boolean.TRUE, convert(" yes "));
        assertEquals(Boolean.TRUE, convert("Y"));
        assertEquals(Boolean.FALSE, convert("no"));
        assertEquals(Boolean.FALSE, convert("N"));
    }

    public void testStringBooleanReturnsNullForNullInput() {
        assertNull(convert(null));
    }

    public void testStringBooleanRejectsUnrecognizedInput() {
        assertRejected("maybe");
        assertRejected("yesterday");
    }

    private void assertRejected(String source) {
        try {
            convert(source);
            fail("Expected an unrecognized boolean value to be rejected");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }

    @SuppressWarnings("unchecked")
    private Boolean convert(String source) {
        MappingContext<String, Boolean> context = (MappingContext<String, Boolean>) Proxy.newProxyInstance(
                MappingContext.class.getClassLoader(),
                new Class<?>[]{MappingContext.class},
                (proxy, method, arguments) -> method.getName().equals("getSource") ? source : null);
        return MapperConverters.STRING_BOOLEAN.convert(context);
    }
}