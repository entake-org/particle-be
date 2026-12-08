package io.entake.particle.smartystreets.services;

import junit.framework.TestCase;

import java.util.Map;

public class SmartyStreetsCodeMapTest extends TestCase {

    public void testProvidesDescriptionsForVerificationAndDeliveryCodes() {
        Map<String, String> codes = SmartyStreetsCodeMap.getCodes();

        assertTrue(codes.size() > 40);
        assertEquals("City/state/ZIP + street are all valid.", codes.get("AA"));
        assertEquals("Confirmed address without private mailbox (PMB) info.", codes.get("R1"));
        assertEquals("Address not found", codes.get("F#"));
        assertSame(codes, SmartyStreetsCodeMap.getCodes());
    }
}