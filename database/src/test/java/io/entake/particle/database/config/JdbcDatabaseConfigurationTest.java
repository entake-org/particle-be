package io.entake.particle.database.config;

import junit.framework.TestCase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;

import javax.sql.DataSource;

public class JdbcDatabaseConfigurationTest extends TestCase {

    public void testCreatesJdbcTemplateAndSimpleJdbcCallForDatasource() {
        DataSource dataSource = org.mockito.Mockito.mock(DataSource.class);
        JdbcDatabaseConfiguration configuration = new JdbcDatabaseConfiguration();

        JdbcTemplate template = configuration.jdbcTemplate(dataSource);
        SimpleJdbcCall simpleJdbcCall = configuration.simpleJdbcCall(dataSource);

        assertSame(dataSource, template.getDataSource());
        assertNotNull(simpleJdbcCall);
    }
}