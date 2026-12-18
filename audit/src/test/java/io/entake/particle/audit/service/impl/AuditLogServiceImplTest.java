package io.entake.particle.audit.service.impl;

import io.entake.particle.audit.model.AuditEventDTO;
import io.entake.particle.audit.service.AuditLogWriterService;
import junit.framework.TestCase;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AuditLogServiceImplTest extends TestCase {

    public void testMissingAuthenticationDoesNotPreventAuditEvent() {
        SecurityContextHolder.clearContext();
        CapturingAuditLogWriter writer = new CapturingAuditLogWriter();

        new AuditLogServiceImpl(writer).generateLogs(new FieldIdentifier("item-1"), "READ", "app", "function");

        assertEquals(1, writer.events.size());
        assertEquals("item-1", writer.events.getFirst().getIdentifier());
        assertNull(writer.events.getFirst().getUserName());
        assertNotNull(writer.events.getFirst().getRoles());
        assertTrue(writer.events.getFirst().getRoles().isEmpty());
    }

    public void testMissingIdentifierMethodDoesNotAbortCollectionLogging() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "test-user", "password", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        CapturingAuditLogWriter writer = new CapturingAuditLogWriter();

        try {
            new AuditLogServiceImpl(writer).generateLogs(List.of(
                    new FieldIdentifier("field-item"),
                    new MethodIdentifier("method-item"),
                    new Object()), "READ", "app", "function");
        } finally {
            SecurityContextHolder.clearContext();
        }

        assertEquals(2, writer.events.size());
        assertEquals("field-item", writer.events.get(0).getIdentifier());
        assertEquals("method-item", writer.events.get(1).getIdentifier());
        assertEquals("test-user", writer.events.get(0).getUserName());
        assertEquals(List.of("ROLE_USER"), writer.events.get(0).getRoles());
    }

    public void testObjectWithoutIdentifierIsSkipped() {
        CapturingAuditLogWriter writer = new CapturingAuditLogWriter();

        new AuditLogServiceImpl(writer).generateLogs(new Object(), "READ", "app", "function");

        assertTrue(writer.events.isEmpty());
    }

    public void testNullIdentifierFieldFallsBackToGetter() {
        CapturingAuditLogWriter writer = new CapturingAuditLogWriter();

        new AuditLogServiceImpl(writer).generateLogs(new NullFieldIdentifier(), "READ", "app", "function");

        assertEquals(1, writer.events.size());
        assertEquals("getter-id", writer.events.getFirst().getIdentifier());
    }

    public void testNullResultDoesNotWriteAnEmptyEventList() {
        CapturingAuditLogWriter writer = new CapturingAuditLogWriter();

        new AuditLogServiceImpl(writer).generateLogs(null, "READ", "app", "function");

        assertEquals(0, writer.writeCount);
    }

    public void testNullPrincipalAndAuthoritiesProduceEmptyRoleList() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(null);
        when(authentication.getAuthorities()).thenReturn(null);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        CapturingAuditLogWriter writer = new CapturingAuditLogWriter();

        try {
            new AuditLogServiceImpl(writer).generateLogs(new FieldIdentifier("item-2"), "READ", "app", "function");
        } finally {
            SecurityContextHolder.clearContext();
        }

        assertNull(writer.events.getFirst().getUserName());
        assertTrue(writer.events.getFirst().getRoles().isEmpty());
    }

    private static class CapturingAuditLogWriter implements AuditLogWriterService {
        private List<AuditEventDTO> events = new ArrayList<>();
        private int writeCount;

        @Override
        public void writeAuditLogs(List<AuditEventDTO> events) {
            writeCount++;
            this.events = new ArrayList<>(events);
        }
    }

    private static class FieldIdentifier {
        private final String identifier;

        private FieldIdentifier(String identifier) {
            this.identifier = identifier;
        }
    }

    private static class MethodIdentifier {
        private final String identifier;

        private MethodIdentifier(String identifier) {
            this.identifier = identifier;
        }

        private String getIdentifier() {
            return identifier;
        }
    }

    private static class NullFieldIdentifier {
        private String identifier;

        private String getIdentifier() {
            return "getter-id";
        }
    }
}