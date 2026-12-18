package io.entake.particle.database.util;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import junit.framework.TestCase;

import java.lang.reflect.Proxy;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;

import static org.mockito.Mockito.mock;

public class DeregisterJdbcDriverContextListenerTest extends TestCase {

    public void testContextInitializedIsSafeAndDoesNotMutateDrivers() throws Exception {
        Driver driver = driver();
        DriverManager.registerDriver(driver);
        try {
            new DeregisterJdbcDriverContextListener().contextInitialized(event());
            assertTrue(isRegistered(driver));
        } finally {
            DriverManager.deregisterDriver(driver);
        }
    }

    public void testContextDestroyedDeregistersDriversOwnedByCurrentContextClassLoader() throws Exception {
        List<Driver> driversBefore = Collections.list(DriverManager.getDrivers());
        Driver driver = driver();
        ClassLoader originalContextClassLoader = Thread.currentThread().getContextClassLoader();
        DriverManager.registerDriver(driver);

        try {
            Thread.currentThread().setContextClassLoader(driver.getClass().getClassLoader());
            new DeregisterJdbcDriverContextListener().contextDestroyed(event());
            assertFalse(isRegistered(driver));
        } finally {
            Thread.currentThread().setContextClassLoader(originalContextClassLoader);
            if (isRegistered(driver)) {
                DriverManager.deregisterDriver(driver);
            }
            for (Driver existing : driversBefore) {
                if (!isRegistered(existing)) {
                    DriverManager.registerDriver(existing);
                }
            }
        }
    }

    public void testContextDestroyedLeavesDriversOwnedByAnotherClassLoaderRegistered() throws Exception {
        Driver driver = driver();
        DriverManager.registerDriver(driver);
        ClassLoader originalContextClassLoader = Thread.currentThread().getContextClassLoader();

        try {
            Thread.currentThread().setContextClassLoader(new ClassLoader(originalContextClassLoader) { });
            new DeregisterJdbcDriverContextListener().contextDestroyed(event());
            assertTrue(isRegistered(driver));
        } finally {
            Thread.currentThread().setContextClassLoader(originalContextClassLoader);
            DriverManager.deregisterDriver(driver);
        }
    }

    private ServletContextEvent event() {
        return new ServletContextEvent(mock(ServletContext.class));
    }

    private boolean isRegistered(Driver expected) {
        for (Driver driver : Collections.list(DriverManager.getDrivers())) {
            if (driver == expected) {
                return true;
            }
        }
        return false;
    }

    private Driver driver() {
        return (Driver) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Driver.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "acceptsURL", "jdbcCompliant" -> false;
                    case "getMajorVersion" -> 1;
                    case "getMinorVersion" -> 0;
                    case "getPropertyInfo" -> new DriverPropertyInfo[0];
                    case "getParentLogger" -> Logger.getGlobal();
                    case "connect" -> null;
                    default -> null;
                });
    }
}