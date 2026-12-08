package io.entake.particle.security.models;

import junit.framework.TestCase;

public class OAuthUserDetailsTest extends TestCase {

    public void testNameAndEmailProperties() {
        OAuthUserDetails details = new OAuthUserDetails();
        details.setName("Jane Doe");
        details.setEmail("jane@example.com");

        assertEquals("Jane Doe", details.getName());
        assertEquals("jane@example.com", details.getEmail());
    }
}