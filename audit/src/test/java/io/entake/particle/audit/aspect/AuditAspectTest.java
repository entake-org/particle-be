package io.entake.particle.audit.aspect;

import io.entake.particle.audit.annotation.Auditable;
import io.entake.particle.audit.annotation.AuditableType;
import io.entake.particle.audit.service.AuditLogService;
import junit.framework.TestCase;
import org.aspectj.lang.ProceedingJoinPoint;

import java.lang.reflect.Method;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AuditAspectTest extends TestCase {

    public void testAroundAdviceReturnsEndpointResultAndRecordsAnnotationMetadata() throws Throwable {
        AuditLogService auditLogService = mock(AuditLogService.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Object result = new Object();
        when(joinPoint.proceed()).thenReturn(result);
        Auditable auditable = getClass().getDeclaredMethod("auditedEndpoint").getAnnotation(Auditable.class);

        Object actual = new AuditAspect(auditLogService).aroundAdvice(joinPoint, auditable);

        assertSame(result, actual);
        verify(auditLogService).generateLogs(result, "TRANSACTION", "orders", "create");
    }

    @Auditable(type = AuditableType.TRANSACTION, app = "orders", function = "create")
    private void auditedEndpoint() {
    }
}