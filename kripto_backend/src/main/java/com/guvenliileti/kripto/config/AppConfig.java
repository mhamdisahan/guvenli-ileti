package com.guvenliileti.kripto.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

@Configuration
public class AppConfig {
    @Bean("dbHealthIndicator")
    public HealthIndicator dbHealthIndicator(@Qualifier("kriptoDataSource") DataSource dataSource) {
        return () -> {
            try (Connection connection = dataSource.getConnection()) {
                return connection.isValid(2) ? Health.up().build() : Health.down().build();
            } catch (SQLException exception) {
                return Health.down().build();
            }
        };
    }
}
