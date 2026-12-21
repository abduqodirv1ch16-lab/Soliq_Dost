package uz.pdp.soliqDost.config;

import jakarta.persistence.EntityManagerFactory;
import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.Properties;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(basePackages = "uz.pdp.soliqDost.repository")
@PropertySource("classpath:application.properties")
public class DatabaseConfig {

    private final Environment env;

    public DatabaseConfig(Environment env) {
        this.env = env;
    }

    @Bean
    public DataSource dataSource() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();

        dataSource.setDriverClassName(
                env.getRequiredProperty("spring.datasource.jdbc.driver")
        );
        dataSource.setUrl(
                env.getRequiredProperty("spring.datasource.jdbc.url")
        );
        dataSource.setUsername(
                env.getRequiredProperty("spring.datasource.jdbc.username")
        );
        dataSource.setPassword(
                env.getRequiredProperty("spring.datasource.jdbc.password")
        );

        return dataSource;
    }

    @Bean(initMethod = "migrate")
    public Flyway flyway(DataSource dataSource) {
        String location = env.getProperty("spring.flyway.locations", "classpath:db/migration");
        String schema = env.getProperty("spring.datasource.jdbc.schema", "public");

        return Flyway.configure()
                .dataSource(dataSource)
                .schemas(schema)
                .locations(location)
                .baselineOnMigrate(true)
                .outOfOrder(true)
                .load();
    }

    @Bean
    @DependsOn("flyway")
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(
            DataSource dataSource
    ) {
        LocalContainerEntityManagerFactoryBean factory =
                new LocalContainerEntityManagerFactoryBean();

        factory.setDataSource(dataSource);
        factory.setPackagesToScan("uz.pdp.soliqDost.domain.entity");
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());

        Properties properties = new Properties();
        properties.put(
                "hibernate.hbm2ddl.auto",
                env.getRequiredProperty("spring.jpa.hibernate.ddl-auto")
        );
        properties.put(
                "hibernate.show_sql",
                env.getRequiredProperty("spring.jpa.show-sql")
        );
        properties.put(
                "hibernate.format_sql",
                env.getRequiredProperty("spring.jpa.properties.hibernate.format_sql")
        );
        properties.put(
                "hibernate.default_schema",
                env.getProperty("spring.datasource.jdbc.schema", "public")
        );

        factory.setJpaProperties(properties);
        return factory;
    }

    @Bean
    public PlatformTransactionManager transactionManager(
            EntityManagerFactory entityManagerFactory
    ) {
        return new JpaTransactionManager(entityManagerFactory);
    }
    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}