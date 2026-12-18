package io.entake.particle.core.model;

import junit.framework.TestCase;

public class IdDTOTest extends TestCase {

    public void testIntegerAndStringIds() {
        assertEquals("42", new IdDTO(42).getId());

        IdDTO dto = new IdDTO();
        dto.setId("id-1");
        assertEquals("id-1", dto.getId());
    }
}