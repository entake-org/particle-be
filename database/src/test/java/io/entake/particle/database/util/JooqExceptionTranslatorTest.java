package io.entake.particle.database.util;

import junit.framework.TestCase;
import org.jooq.ExecuteContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DefaultConfiguration;
import org.springframework.dao.DataAccessException;

import java.sql.SQLException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class JooqExceptionTranslatorTest extends TestCase {

    public void testTranslatesSqlExceptionUsingDialect() {
        ExecuteContext context = mock(ExecuteContext.class);
        when(context.sqlException()).thenReturn(new SQLException("duplicate", "23505"));
        DefaultConfiguration configuration = new DefaultConfiguration();
        configuration.set(SQLDialect.H2);
        when(context.configuration()).thenReturn(configuration);
        when(context.sql()).thenReturn("insert into records values (?)");

        new JooqExceptionTranslator().exception(context);

        org.mockito.ArgumentCaptor<RuntimeException> translated = org.mockito.ArgumentCaptor.forClass(RuntimeException.class);
        verify(context).exception(translated.capture());
        assertTrue(translated.getValue() instanceof DataAccessException);
    }

    public void testDoesNotReplaceExceptionWhenNoSqlExceptionExists() {
        ExecuteContext context = mock(ExecuteContext.class);
        when(context.sqlException()).thenReturn(null);

        new JooqExceptionTranslator().exception(context);

        verify(context, never()).exception(org.mockito.ArgumentMatchers.any(RuntimeException.class));
    }

    public void testUsesSqlStateTranslatorWhenDialectIsNull() {
        ExecuteContext context = mock(ExecuteContext.class);
        when(context.sqlException()).thenReturn(new SQLException("connection failed", "08006"));
        when(context.configuration()).thenReturn(new DefaultConfiguration());
        when(context.sql()).thenReturn("select 1");

        new JooqExceptionTranslator().exception(context);

        org.mockito.ArgumentCaptor<RuntimeException> translated = org.mockito.ArgumentCaptor.forClass(RuntimeException.class);
        verify(context).exception(translated.capture());
        assertTrue(translated.getValue() instanceof DataAccessException);
    }
}