package io.entake.particle.database.config;

import junit.framework.TestCase;
import org.jooq.SQLDialect;
import org.jooq.impl.DataSourceConnectionProvider;
import org.jooq.impl.DefaultConfiguration;
import org.jooq.impl.DefaultDSLContext;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;

import javax.sql.DataSource;

public class JooqDatabaseConfigurationTest extends TestCase {

    public void testBuildsJooqConfigurationAndDslContext() {
        JooqDatabaseConfiguration configuration = new TestConfiguration();
        DataSource dataSource = org.mockito.Mockito.mock(DataSource.class);
        DataSourceConnectionProvider connectionProvider = configuration.connectionProvider(
                new TransactionAwareDataSourceProxy(dataSource));
        var exceptionTranslator = configuration.exceptionTranslator();

        DefaultConfiguration jooqConfiguration = configuration.jooqConfig(connectionProvider, exceptionTranslator);
        DefaultDSLContext dslContext = configuration.dslContext(jooqConfiguration);

        assertEquals(SQLDialect.H2, jooqConfiguration.dialect());
        assertSame(connectionProvider, jooqConfiguration.connectionProvider());
        assertNotNull(jooqConfiguration.executeListenerProviders());
        assertNotNull(dslContext);
    }

    private static class TestConfiguration extends JooqDatabaseConfiguration {
        @Override
        public SQLDialect getSQLDialect() {
            return SQLDialect.H2;
        }
    }
}