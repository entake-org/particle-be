package io.entake.particle.core.dozer;

import junit.framework.TestCase;
import org.modelmapper.ModelMapper;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class DozerMapperPlusTest extends TestCase {

    public void testMapsSingleObjectWithAndWithoutMapId() {
        ModelMapper mapper = mock(ModelMapper.class);
        Source source = new Source("value");
        Destination destination = new Destination();
        when(mapper.map(source, Destination.class)).thenReturn(destination);
        when(mapper.map(source, Destination.class, "custom-map")).thenReturn(destination);
        DozerMapperPlus dozerMapper = new DozerMapperPlus(mapper);

        assertSame(destination, dozerMapper.map(source, Destination.class));
        assertSame(destination, dozerMapper.map(source, Destination.class, "custom-map"));
        assertNull(dozerMapper.map(null, Destination.class));
        assertNull(dozerMapper.map(null, Destination.class, "custom-map"));
        verify(mapper).map(source, Destination.class);
        verify(mapper).map(source, Destination.class, "custom-map");
    }

    public void testMapsListsAndTreatsNullSourceAsEmptyList() {
        ModelMapper mapper = new ModelMapper();
        DozerMapperPlus dozerMapper = new DozerMapperPlus(mapper);

        List<Destination> mapped = dozerMapper.mapList(List.of(new Source("one"), new Source("two")), Destination.class);

        assertEquals(List.of("one", "two"), mapped.stream().map(Destination::getValue).toList());
        assertTrue(dozerMapper.mapList(null, Destination.class).isEmpty());
    }

    public static class Source {
        private String value;

        public Source(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }
    }

    public static class Destination {
        private String value;

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }
    }
}