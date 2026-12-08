package io.entake.particle.core.dozer;

import junit.framework.TestCase;
import org.modelmapper.AbstractConverter;
import org.modelmapper.spi.MappingContext;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Date;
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

    public void testBooleanStringConverterHandlesTrueFalseAndNull() {
        assertEquals("Yes", convert(MapperConverters.BOOLEAN_STRING, Boolean.TRUE));
        assertEquals("No", convert(MapperConverters.BOOLEAN_STRING, Boolean.FALSE));
        assertEquals("No", convert(MapperConverters.BOOLEAN_STRING, null));
    }

    public void testDateTimeDateConvertersUseUtcAndSupportNull() {
        LocalDateTime timestamp = LocalDateTime.of(2026, 12, 8, 12, 30);
        Date expected = Date.from(timestamp.toInstant(ZoneOffset.UTC));

        assertEquals(expected, convert(MapperConverters.LOCALDATETIME_DATE, timestamp));
        assertNull(convert(MapperConverters.LOCALDATETIME_DATE, null));
        assertEquals(timestamp, convert(MapperConverters.DATE_LOCALDATETIME, expected));
        assertNull(convert(MapperConverters.DATE_LOCALDATETIME, null));
    }

    public void testStringTrimmerPreservesNullAndTrimsText() {
        assertEquals("value", convert(MapperConverters.TRIM_STRING, "  value  "));
        assertNull(convert(MapperConverters.TRIM_STRING, null));
    }

    public void testBooleanByteConverterMapsNullFalseAndTrue() {
        assertEquals(Byte.valueOf((byte) 0), convert(MapperConverters.BOOLEAN_BYTE, null));
        assertEquals(Byte.valueOf((byte) 0), convert(MapperConverters.BOOLEAN_BYTE, Boolean.FALSE));
        assertEquals(Byte.valueOf((byte) 1), convert(MapperConverters.BOOLEAN_BYTE, Boolean.TRUE));
    }

    public void testOffsetDateTimeConvertersUseUtcAndSupportNull() {
        LocalDateTime timestamp = LocalDateTime.of(2026, 12, 8, 12, 30);
        OffsetDateTime offsetTimestamp = timestamp.atOffset(ZoneOffset.UTC);

        assertEquals(offsetTimestamp, convert(MapperConverters.LOCALDATETIME_OFFSETDATETIME, timestamp));
        assertNull(convert(MapperConverters.LOCALDATETIME_OFFSETDATETIME, null));
        assertEquals(timestamp, convert(MapperConverters.OFFSETDATETIME_LOCALDATETIME, offsetTimestamp));
        assertNull(convert(MapperConverters.OFFSETDATETIME_LOCALDATETIME, null));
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
        return convert(MapperConverters.STRING_BOOLEAN, source);
    }

    @SuppressWarnings("unchecked")
    private <S, D> D convert(AbstractConverter<S, D> converter, S source) {
        MappingContext<String, Boolean> context = (MappingContext<String, Boolean>) Proxy.newProxyInstance(
                MappingContext.class.getClassLoader(),
                new Class<?>[]{MappingContext.class},
                (proxy, method, arguments) -> method.getName().equals("getSource") ? source : null);
        return converter.convert((MappingContext<S, D>) context);
    }
}