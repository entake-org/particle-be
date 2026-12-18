package io.entake.particle.smartystreets.model;

import junit.framework.TestCase;

public class CoordinatesDTOTest extends TestCase {

    public void testConstructorsAndCoordinates() {
        CoordinatesDTO coordinates = new CoordinatesDTO(10.5, -20.25);
        assertEquals(10.5, coordinates.getLatitude());
        assertEquals(-20.25, coordinates.getLongitude());

        CoordinatesDTO empty = new CoordinatesDTO();
        empty.setLatitude(1.5);
        empty.setLongitude(2.5);
        assertEquals(1.5, empty.getLatitude());
        assertEquals(2.5, empty.getLongitude());
    }
}