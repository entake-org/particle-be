package io.entake.particle.smartystreets.model;

import junit.framework.TestCase;

import java.util.List;

public class AddressResultDTOTest extends TestCase {

    public void testAddressPropertiesAndAddressTypeDescriptions() {
        AddressResultDTO dto = new AddressResultDTO();
        CoordinatesDTO coordinates = new CoordinatesDTO(1.0, 2.0);
        dto.setInputId("id");
        dto.setAddressee("name");
        dto.setLine1("line 1");
        dto.setLine2("line 2");
        dto.setCity("city");
        dto.setState("state");
        dto.setZipcode("zip");
        dto.setZip4("zip4");
        dto.setUrbanization("urbanization");
        dto.setAddressType("F");
        dto.setCountyFipsCode("12345");
        dto.setCountyName("county");
        dto.setPostnetBarcode("barcode");
        dto.setCoordinates(coordinates);

        assertEquals("id", dto.getInputId());
        assertEquals("name", dto.getAddressee());
        assertEquals("line 1", dto.getLine1());
        assertEquals("line 2", dto.getLine2());
        assertEquals("city", dto.getCity());
        assertEquals("state", dto.getState());
        assertEquals("zip", dto.getZipcode());
        assertEquals("zip4", dto.getZip4());
        assertEquals("urbanization", dto.getUrbanization());
        assertEquals('F', dto.getAddressType());
        assertEquals("12345", dto.getCountyFipsCode());
        assertEquals("county", dto.getCountyName());
        assertEquals("barcode", dto.getPostnetBarcode());
        assertSame(coordinates, dto.getCoordinates());
        assertEquals("Full Match", dto.getAddressTypeDescription());

        assertDescription(dto, 'G', "General Delivery - Held for Pickup at the Post Office");
        assertDescription(dto, 'H', "High-rise");
        assertDescription(dto, 'P', "PO Box");
        assertDescription(dto, 'R', "Rural Route or Highway Contract - May have Box Number Ranges");
        assertDescription(dto, 'S', "Street");
        assertDescription(dto, 'X', "N/A");
        dto.setAddressType("");
        assertEquals('X', dto.getAddressType());
    }

    public void testMatchInformationClassifiesPerfectIssueAndNoMatch() {
        AddressResultDTO dto = new AddressResultDTO();
        List<String> notes = List.of("note");

        dto.setMatchInformation("y", notes);
        assertTrue(dto.isPerfectMatch());
        assertFalse(dto.isMatchWithIssues());
        assertFalse(dto.isNoMatch());
        assertSame(notes, dto.getMatchNotes());

        dto.setMatchInformation("S", notes);
        assertFalse(dto.isPerfectMatch());
        assertTrue(dto.isMatchWithIssues());
        assertFalse(dto.isNoMatch());

        dto.setMatchInformation("N", notes);
        assertFalse(dto.isPerfectMatch());
        assertFalse(dto.isMatchWithIssues());
        assertTrue(dto.isNoMatch());
    }

    private void assertDescription(AddressResultDTO dto, char type, String description) {
        dto.setAddressType(type);
        assertEquals(description, dto.getAddressTypeDescription());
    }
}