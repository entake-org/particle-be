package io.entake.particle.database.util;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;

/**
 * This servlet context listener handles forcibly destroying the JDBC driver, which can cause memory leaks and
 * unintended behavior in the application.
 *
 * See: http://stackoverflow.com/questions/3320400/to-prevent-a-memory-leak-the-jdbc-driver-has-been-forcibly-unregistered/23912257#23912257
 *
 * @author ndimola
 *
 */
@Slf4j
@Component
public class DeregisterJdbcDriverContextListener implements ServletContextListener {

    /**
	 * On Context Destruction, deregister the JDBC Driver to avoid memory leaks/hanging connections
	 */
	public final void contextDestroyed(ServletContextEvent sce) {
		// Deregister JDBC drivers in this context's ClassLoader:
		// Get the webapp's ClassLoader
		ClassLoader cl = Thread.currentThread().getContextClassLoader();
		// Loop through all drivers
		Enumeration<Driver> drivers = DriverManager.getDrivers();
		while (drivers.hasMoreElements()) {
			Driver driver = drivers.nextElement();
			if (driver.getClass().getClassLoader() == cl) {
				// This driver was registered by the webapp's ClassLoader, so deregister it:
				try {
					log.info("Deregistering JDBC driver {}", driver);
					DriverManager.deregisterDriver(driver);
				} catch (SQLException ex) {
					log.error("Error deregistering JDBC driver {}", driver, ex);
				}
			} else {
				// driver was not registered by the webapp's ClassLoader and may be in use elsewhere
				log.trace("Not deregistering JDBC driver {} as it does not belong to this webapp's ClassLoader", driver);
			}
		}
	}

	public void contextInitialized(ServletContextEvent sce) {
		// Do nothing
	}

}
