package com.guvenliileti.kripto.config.db;

import com.zaxxer.hikari.HikariDataSource;
import org.hibernate.jpa.HibernatePersistenceProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import java.util.Properties;

/**
 */
@EnableJpaRepositories(basePackages = "com.guvenliileti.kripto.repository.jpa.kripto",
        entityManagerFactoryRef = "kriptoEntityManagerFactoryBean",
        transactionManagerRef = "kriptoTransactionManager")
@EnableTransactionManagement
@Configuration
public class KriptoDbConfig {

    public final static String PERSISTENCE_UNIT_NAME = "kriptoPersistenceUnit";
    private final static String MODEL_PACKAGE = "com.guvenliileti.kripto.entity";
    private final static Properties JPA_PROPERTIES = new Properties() {{
        put("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect"); //org.hibernate.spatial.dialect.postgis.PostgisPG95Dialect
    }};

    @Qualifier("kriptoDataSourceProperties")
    @Bean
    @Primary
    @ConfigurationProperties("kripto.datasource")
    public DataSourceProperties kriptoDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Qualifier("kriptoDataSource")
    @Bean
    @ConfigurationProperties("kripto.datasource.hikari")
    public HikariDataSource kriptoDataSource(@Qualifier("kriptoDataSourceProperties") DataSourceProperties kriptoDataSourceProperties) {
        return kriptoDataSourceProperties
                .initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }


    @Qualifier("kriptoEntityManagerFactoryBean")
    @Bean
    public LocalContainerEntityManagerFactoryBean kriptoEntityManagerFactoryBean(@Qualifier("kriptoDataSource") HikariDataSource kriptoDataSource) {
        return new LocalContainerEntityManagerFactoryBean() {{
            setDataSource(kriptoDataSource);
            setPersistenceProviderClass(HibernatePersistenceProvider.class);
            setPersistenceUnitName(PERSISTENCE_UNIT_NAME);
            setPackagesToScan(MODEL_PACKAGE);
            setJpaProperties(JPA_PROPERTIES);
        }};
    }

    @Qualifier("kriptoTransactionManager")
    @Bean
    public PlatformTransactionManager kriptoTransactionManager(@Qualifier("kriptoEntityManagerFactoryBean") LocalContainerEntityManagerFactoryBean kriptoEntityManagerFactoryBean) {
        JpaTransactionManager transactionManager = new JpaTransactionManager();
        transactionManager.setEntityManagerFactory(kriptoEntityManagerFactoryBean.getObject());
        return transactionManager;
    }
}
