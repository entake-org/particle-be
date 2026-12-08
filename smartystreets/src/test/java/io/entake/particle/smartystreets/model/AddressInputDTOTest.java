package io.entake.particle.smartystreets.model;

import junit.framework.TestCase;

public class AddressInputDTOTest extends TestCase {

    public void testConstructorAndValidationRequirements() {
        AddressInputDTO empty = new AddressInputDTO();
        assertFalse(empty.isValidInput());

        AddressInputDTO streetOnly = new AddressInputDTO();
        streetOnly.setStreet("1 Main St");
        assertFalse(streetOnly.isValidInput());

        AddressInputDTO cityState = new AddressInputDTO("1 Main St", "Apt 2", "Springfield", "IL", null);
        assertTrue(cityState.isValidInput());
        assertEquals("1 Main St", cityState.getStreet());
        assertEquals("Apt 2", cityState.getSecondary());

        AddressInputDTO zipcode = new AddressInputDTO();
        zipcode.setStreet("1 Main St");
        zipcode.setZipcode("62701");
        assertTrue(zipcode.isValidInput());

        AddressInputDTO lastline = new AddressInputDTO();
        lastline.setStreet("1 Main St");
        lastline.setLastline("Springfield, IL 62701");
        lastline.setCity("Ignored City");
        lastline.setState("XX");
        lastline.setZipcode("00000");
        assertTrue(lastline.isValidInput());
        assertNull(lastline.getCity());
        assertNull(lastline.getState());
        assertNull(lastline.getZipcode());
    }

    public void testAllInputFieldsCanBeSetAndRead() {
        AddressInputDTO dto = new AddressInputDTO();
        dto.setInputId("id");
        dto.setStreet("street");
        dto.setStreet2("street2");
        dto.setSecondary("secondary");
        dto.setCity("city");
        dto.setState("state");
        dto.setZipcode("zip");
        dto.setLastline(null);
        dto.setAddressee("name");
        dto.setUrbanization("urbanization");

        assertEquals("id", dto.getInputId());
        assertEquals("street", dto.getStreet());
        assertEquals("street2", dto.getStreet2());
        assertEquals("secondary", dto.getSecondary());
        assertEquals("city", dto.getCity());
        assertEquals("state", dto.getState());
        assertEquals("zip", dto.getZipcode());
        assertNull(dto.getLastline());
        assertEquals("name", dto.getAddressee());
        assertEquals("urbanization", dto.getUrbanization());
    }
}