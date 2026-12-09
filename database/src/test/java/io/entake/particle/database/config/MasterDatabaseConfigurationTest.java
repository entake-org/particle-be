package io.entake.particle.database.config;

import com.zaxxer.hikari.HikariDataSource;
import junit.framework.TestCase;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;

import javax.sql.DataSource;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

public class MasterDatabaseConfigurationTest extends TestCase {

    public void testCreatesHikariDataSourceAndDetectsH2Driver() {
        HikariDataSource dataSource = (HikariDataSource) new MasterDatabaseConfiguration().dataSource(environment(
                "jdbc:h2:mem:particle-test;DB_CLOSE_DELAY=-1", null, null));

        try {
            assertEquals("org.h2.Driver", dataSource.getDriverClassName());
            assertEquals("particle-test-pool", dataSource.getPoolName());
            assertEquals("SELECT 1", dataSource.getConnectionTestQuery());
        } finally {
            dataSource.close();
        }
    }

    public void testUsesConservativeHikariDefaults() {
        StandardEnvironment environment = environment(Map.of(
                "spring.datasource.url", "jdbc:h2:mem:particle-defaults;DB_CLOSE_DELAY=-1",
                "spring.datasource.username", "sa",
                "spring.datasource.password", "",
                "spring.datasource.maximumPoolSize", "6"));
        HikariDataSource dataSource = (HikariDataSource) new MasterDatabaseConfiguration().dataSource(environment);

        try {
            assertEquals(6, dataSource.getMaximumPoolSize());
            assertEquals(6, dataSource.getMinimumIdle());
            assertEquals(30000L, dataSource.getConnectionTimeout());
            assertEquals(0L, dataSource.getLeakDetectionThreshold());
            assertNull(dataSource.getConnectionTestQuery());
            assertTrue(dataSource.getDataSourceProperties().isEmpty());
        } finally {
            dataSource.close();
        }
    }

    public void testConfiguresDriverPropertiesWithDriverPropertyNames() {
        StandardEnvironment environment = environment(Map.of(
                "spring.datasource.url", "jdbc:h2:mem:particle-driver-properties;DB_CLOSE_DELAY=-1",
                "spring.datasource.username", "sa",
                "spring.datasource.password", "",
                "spring.datasource.cachePrepStmts", "true",
                "spring.datasource.prepStmtCacheSize", "250",
                "spring.datasource.prepStmtCacheSqlLimit", "2048",
                "spring.datasource.useServerPrepStmts", "true"));
        HikariDataSource dataSource = (HikariDataSource) new MasterDatabaseConfiguration().dataSource(environment);

        try {
            assertEquals("true", dataSource.getDataSourceProperties().getProperty("cachePrepStmts"));
            assertEquals("250", dataSource.getDataSourceProperties().getProperty("prepStmtCacheSize"));
            assertEquals("2048", dataSource.getDataSourceProperties().getProperty("prepStmtCacheSqlLimit"));
            assertEquals("true", dataSource.getDataSourceProperties().getProperty("useServerPrepStmts"));
        } finally {
            dataSource.close();
        }
    }

    public void testFallsBackFromMissingJndiDatasourceAndAcceptsDriverOverride() {
        HikariDataSource dataSource = (HikariDataSource) new MasterDatabaseConfiguration().dataSource(environment(
                "jdbc:h2:mem:particle-jndi;DB_CLOSE_DELAY=-1", "org.h2.Driver", "java:comp/env/jdbc/missing"));

        try {
            assertEquals("org.h2.Driver", dataSource.getDriverClassName());
        } finally {
            dataSource.close();
        }
    }

    public void testUnsupportedDatabaseUrlIsRejected() {
        StandardEnvironment environment = new StandardEnvironment();
        Map<String, Object> properties = new HashMap<>();
        properties.put("spring.datasource.url", "jdbc:oracle:thin:@localhost");
        properties.put("spring.datasource.username", "user");
        properties.put("spring.datasource.password", "password");
        environment.getPropertySources().addFirst(new MapPropertySource("test", properties));

        try {
            new MasterDatabaseConfiguration().dataSource(environment);
            fail("Expected an unsupported database to be rejected");
        } catch (RuntimeException expected) {
            assertTrue(expected.getMessage().contains("oracle"));
        }
    }

    public void testDetectsSupportedDriversAndHonorsExplicitOverride() throws Exception {
        MasterDatabaseConfiguration configuration = new MasterDatabaseConfiguration();
        Method getDbDriver = MasterDatabaseConfiguration.class.getDeclaredMethod("getDbDriver", Environment.class, String.class);
        getDbDriver.setAccessible(true);
        StandardEnvironment environment = new StandardEnvironment();

        assertEquals("org.postgresql.Driver", getDbDriver.invoke(configuration, environment, "jdbc:postgresql:db"));
        assertEquals("org.mariadb.jdbc.Driver", getDbDriver.invoke(configuration, environment, "jdbc:mariadb:db"));
        assertEquals("com.mysql.cj.jdbc.Driver", getDbDriver.invoke(configuration, environment, "jdbc:mysql:db"));

        environment.getPropertySources().addFirst(new MapPropertySource("override", Map.of(
                "spring.datasource.driverClassName", "custom.Driver")));
        assertEquals("custom.Driver", getDbDriver.invoke(configuration, environment, "jdbc:postgresql:db"));
    }

    public void testUsesJndiDatasourceWhenAvailable() {
        DataSource expected = org.mockito.Mockito.mock(DataSource.class);
        String oldFactory = System.getProperty("java.naming.factory.initial");
        TestInitialContextFactory.dataSource = expected;
        System.setProperty("java.naming.factory.initial", TestInitialContextFactory.class.getName());
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "spring.datasource.jndi", "jdbc/test")));

        try {
            assertSame(expected, new MasterDatabaseConfiguration().dataSource(environment));
        } finally {
            TestInitialContextFactory.dataSource = null;
            if (oldFactory == null) {
                System.clearProperty("java.naming.factory.initial");
            } else {
                System.setProperty("java.naming.factory.initial", oldFactory);
            }
        }
    }

    public void testCreatesTransactionManagerAndTransactionAwareProxy() {
        DataSource dataSource = org.mockito.Mockito.mock(DataSource.class);
        MasterDatabaseConfiguration configuration = new MasterDatabaseConfiguration();

        DataSourceTransactionManager transactionManager = configuration.transactionManager(dataSource);
        TransactionAwareDataSourceProxy proxy = configuration.transactionAwareDataSource(dataSource);

        assertSame(dataSource, transactionManager.getDataSource());
        assertSame(dataSource, proxy.getTargetDataSource());
    }

    private StandardEnvironment environment(String url, String driver, String jndi) {
        StandardEnvironment environment = new StandardEnvironment();
        Map<String, Object> properties = new HashMap<>();
        properties.put("spring.datasource.url", url);
        properties.put("spring.datasource.username", "sa");
        properties.put("spring.datasource.password", "");
        properties.put("spring.datasource.maximumPoolSize", "2");
        properties.put("spring.datasource.connectionTestQuery", "SELECT 1");
        properties.put("spring.datasource.poolName", "particle-test-pool");
        if (driver != null) {
            properties.put("spring.datasource.driverClassName", driver);
        }
        if (jndi != null) {
            properties.put("spring.datasource.jndi", jndi);
        }
        environment.getPropertySources().addFirst(new MapPropertySource("test", properties));
        return environment;
    }

    private StandardEnvironment environment(Map<String, Object> properties) {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", properties));
        return environment;
    }

    public static class TestInitialContextFactory implements javax.naming.spi.InitialContextFactory {
        private static DataSource dataSource;

        @Override
        public javax.naming.Context getInitialContext(java.util.Hashtable<?, ?> environment) {
            return (javax.naming.Context) java.lang.reflect.Proxy.newProxyInstance(
                    javax.naming.Context.class.getClassLoader(),
                    new Class<?>[]{javax.naming.Context.class},
                    (proxy, method, arguments) -> {
                        if (method.getName().equals("lookup")) {
                            return dataSource;
                        }
                        if (method.getName().equals("getEnvironment")) {
                            return new java.util.Hashtable<>();
                        }
                        return null;
                    });
        }
    }
}