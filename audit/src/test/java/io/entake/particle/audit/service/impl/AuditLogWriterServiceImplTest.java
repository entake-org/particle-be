package io.entake.particle.audit.service.impl;

import io.entake.particle.audit.model.AuditEventDTO;
import junit.framework.TestCase;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AuditLogWriterServiceImplTest extends TestCase {

    public void testWritesEachEventAsJson() throws Exception {
        ObjectMapper objectMapper = mock(ObjectMapper.class);
        AuditEventDTO first = new AuditEventDTO();
        AuditEventDTO second = new AuditEventDTO();
        when(objectMapper.writeValueAsString(first)).thenReturn("{\"identifier\":\"one\"}");
        when(objectMapper.writeValueAsString(second)).thenReturn("{\"identifier\":\"two\"}");

        new AuditLogWriterServiceImpl(objectMapper).writeAuditLogs(List.of(first, second));

        verify(objectMapper).writeValueAsString(first);
        verify(objectMapper).writeValueAsString(second);
    }

    public void testEmptyEventListDoesNotSerializeAnything() {
        ObjectMapper objectMapper = mock(ObjectMapper.class);

        new AuditLogWriterServiceImpl(objectMapper).writeAuditLogs(List.of());

        verify(objectMapper, times(0)).writeValueAsString(org.mockito.ArgumentMatchers.any());
    }
}