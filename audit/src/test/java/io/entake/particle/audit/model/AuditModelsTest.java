package io.entake.particle.audit.model;

import io.entake.particle.audit.annotation.AuditableType;
import junit.framework.TestCase;

import java.util.Date;
import java.util.List;

public class AuditModelsTest extends TestCase {

    public void testAuditEventPropertiesAndAuditableIdentifier() {
        Date timestamp = new Date(123456L);
        AuditEventDTO event = new AuditEventDTO();
        event.setIdentifier("record-1");
        event.setApp("app");
        event.setFunction("update");
        event.setType("TRANSACTION");
        event.setUserName("user");
        event.setRoles(List.of("ROLE_USER"));
        event.setTimestamp(timestamp);

        assertEquals("record-1", event.getIdentifier());
        assertEquals("app", event.getApp());
        assertEquals("update", event.getFunction());
        assertEquals("TRANSACTION", event.getType());
        assertEquals("user", event.getUserName());
        assertEquals(List.of("ROLE_USER"), event.getRoles());
        assertSame(timestamp, event.getTimestamp());

        AuditableDTO auditable = new AuditableDTO();
        auditable.setIdentifier("base-record");
        assertEquals("base-record", auditable.getIdentifier());
        assertEquals(3, AuditableType.values().length);
    }
}