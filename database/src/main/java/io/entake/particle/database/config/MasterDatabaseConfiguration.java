package io.entake.particle.database.config;

import javax.sql.DataSource;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;
import org.springframework.jdbc.datasource.lookup.DataSourceLookupFailureException;
import org.springframework.jdbc.datasource.lookup.JndiDataSourceLookup;
import org.springframework.util.StringUtils;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Base RDBMS configuration. Offers up a dataSource that can be configured using jndi (spring.datasource.jndi).
 * Alternatively, you can provide all the connection parameters required and a HikariCP connection pooled datasource
 * will be created. This makes it viable to build out applications as runnable jar files that have Tomcat/Jetty/etc
 * embedded, and can function as production components without using an external app server.
 *
 * @author ndimola
 */
@Slf4j
public class MasterDatabaseConfiguration {

	@Bean
	public DataSource dataSource(Environment environment) {
		final JndiDataSourceLookup dataSourceLookup = new JndiDataSourceLookup();
		dataSourceLookup.setResourceRef(true);

		DataSource dataSource = null;
		String jndiName = environment.getProperty("spring.datasource.jndi");

		if (StringUtils.hasText(jndiName)) {
			try {
				dataSource = dataSourceLookup.getDataSource(jndiName);
			} catch (DataSourceLookupFailureException e) {
				log.debug("Can't find JNDI Data Source", e);
			}
		}

		if (dataSource == null) {
			log.info("JNDI Data Source Not Found, Using Embedded HikariCP.");

			HikariConfig hikariConfig = new HikariConfig();
			hikariConfig.setJdbcUrl(environment.getRequiredProperty("spring.datasource.url"));
			hikariConfig.setUsername(environment.getRequiredProperty("spring.datasource.username"));
			hikariConfig.setPassword(environment.getRequiredProperty("spring.datasource.password"));
			hikariConfig.setDriverClassName(getDbDriver(environment, hikariConfig.getJdbcUrl()));

			Integer maximumPoolSize = environment.getProperty("spring.datasource.maximumPoolSize", Integer.class);
			if (maximumPoolSize != null) {
				hikariConfig.setMaximumPoolSize(maximumPoolSize);
			}
			Integer minimumIdle = environment.getProperty("spring.datasource.minimumIdle", Integer.class);
			if (minimumIdle != null) {
				hikariConfig.setMinimumIdle(minimumIdle);
			}
			Long connectionTimeout = environment.getProperty("spring.datasource.connectionTimeout", Long.class);
			if (connectionTimeout != null) {
				hikariConfig.setConnectionTimeout(connectionTimeout);
			}
			Long idleTimeout = environment.getProperty("spring.datasource.idleTimeout", Long.class);
			if (idleTimeout != null) {
				hikariConfig.setIdleTimeout(idleTimeout);
			}
			Long maxLifetime = environment.getProperty("spring.datasource.maxLifetime", Long.class);
			if (maxLifetime != null) {
				hikariConfig.setMaxLifetime(maxLifetime);
			}
			Long leakDetectionThreshold = environment.getProperty("spring.datasource.leakDetectionThreshold", Long.class);
			if (leakDetectionThreshold != null) {
				hikariConfig.setLeakDetectionThreshold(leakDetectionThreshold);
			}

			String testQuery = environment.getProperty("spring.datasource.connectionTestQuery");
			if (StringUtils.hasText(testQuery)) {
				hikariConfig.setConnectionTestQuery(testQuery);
			}
			String poolName = environment.getProperty("spring.datasource.poolName");
			if (StringUtils.hasText(poolName)) {
				hikariConfig.setPoolName(poolName);
			}

			addDataSourceProperty(hikariConfig, environment, "cachePrepStmts");
			addDataSourceProperty(hikariConfig, environment, "prepStmtCacheSize");
			addDataSourceProperty(hikariConfig, environment, "prepStmtCacheSqlLimit");
			addDataSourceProperty(hikariConfig, environment, "useServerPrepStmts");

			dataSource = new HikariDataSource(hikariConfig);
		}

		return dataSource;
	}

	private void addDataSourceProperty(HikariConfig hikariConfig, Environment environment, String propertyName) {
		String propertyValue = environment.getProperty("spring.datasource." + propertyName);
		if (propertyValue != null) {
			hikariConfig.addDataSourceProperty(propertyName, propertyValue);
		}
	}

	protected String getDbDriver(Environment environment, String datasourceUrl) {
		String driverClassOverride = environment.getProperty("spring.datasource.driverClassName");
		if (driverClassOverride != null) {
			return driverClassOverride;
		}

		String dbType = datasourceUrl.substring(5);
		dbType = dbType.substring(0, dbType.indexOf(":"));

		if("postgresql".equalsIgnoreCase(dbType)) {
			return "org.postgresql.Driver";
		} else if("mariadb".equalsIgnoreCase(dbType)) {
			return "org.mariadb.jdbc.Driver";
		} else if("mysql".equalsIgnoreCase(dbType)) {
			return "com.mysql.cj.jdbc.Driver";
		} else if ("h2".equalsIgnoreCase(dbType)) {
			return "org.h2.Driver";
		}

		throw new RuntimeException(String.format("Database %s is not supported!", dbType));
	}

	@Bean
	public DataSourceTransactionManager transactionManager(DataSource dataSource) {
		return new DataSourceTransactionManager(dataSource);
	}

	@Primary
	@Bean
	@DependsOn("dataSource")
	public TransactionAwareDataSourceProxy transactionAwareDataSource(DataSource dataSource) {
		return new TransactionAwareDataSourceProxy(dataSource);
	}

}
