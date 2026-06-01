package com.pa_ya.middleware.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * Programmatic HikariCP {@link DataSource} configuration (RF-12).
 *
 * <p>All connection parameters come from environment variables; no credentials
 * are hard-coded (RNF-04).</p>
 */
@Configuration
@Slf4j
public class DataSourceConfig {

    @Value("${spring.datasource.url}")
    private String jdbcUrl;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    @Value("${HIKARI_POOL_SIZE:10}")
    private int maximumPoolSize;

    @Value("${HIKARI_MIN_IDLE:2}")
    private int minimumIdle;

    @Value("${HIKARI_IDLE_TIMEOUT:30000}")
    private long idleTimeout;

    @Value("${HIKARI_CONNECTION_TIMEOUT:20000}")
    private long connectionTimeout;

    @Value("${HIKARI_MAX_LIFETIME:1800000}")
    private long maxLifetime;

    /**
     * Creates and configures the primary HikariCP {@link DataSource}.
     *
     * @return configured {@link HikariDataSource}
     */
    @Bean
    @Primary
    public DataSource dataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        config.setMaximumPoolSize(maximumPoolSize);
        config.setMinimumIdle(minimumIdle);
        config.setIdleTimeout(idleTimeout);
        config.setConnectionTimeout(connectionTimeout);
        config.setMaxLifetime(maxLifetime);
        config.setPoolName("MiddlewareHikariPool");
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        return new HikariDataSource(config);
    }
}
