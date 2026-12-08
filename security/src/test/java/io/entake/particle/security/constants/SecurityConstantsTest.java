package io.entake.particle.security.constants;

import junit.framework.TestCase;

public class SecurityConstantsTest extends TestCase {

    public void testSecurityUrlsAndRoleExpressionConstants() {
        assertEquals("/api/public/**", AntMatchers.PERMITTED_URLS[0]);
        assertEquals("/actuator/**", AntMatchers.PERMITTED_URLS[1]);
        assertEquals("/api/**", AntMatchers.AUTHENTICATED_URLS[0]);
        assertEquals("ROLE_USER", SecurityRoles.USER_ROLE);
        assertEquals("hasRole('ROLE_USER')", SecurityRoles.SS_USER);
        assertNotNull(new SecurityRoles());
    }
}