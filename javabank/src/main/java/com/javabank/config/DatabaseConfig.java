package com.javabank.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configures the SQLite JDBC DataSource and creates the schema on startup.
 * Foreign keys are enforced (SQLite disables them by default).
 */
@Configuration
public class DatabaseConfig {

    @Bean
    public DataSource dataSource(@Value("${javabank.db.url}") String url) throws IOException {
        Files.createDirectories(Path.of("data"));
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setBusyTimeout(5000);
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        SQLiteDataSource ds = new SQLiteDataSource(config);
        ds.setUrl(url);
        return ds;
    }

    /** Runs schema.sql (idempotent: CREATE TABLE IF NOT EXISTS) every time the app starts. */
    @Bean
    public DatabaseInitializer databaseInitializer(DataSource dataSource) {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"));
        populator.execute(dataSource);
        return new DatabaseInitializer();
    }

    /** Marker bean so other components can depend on the schema being ready. */
    public static class DatabaseInitializer { }
}
