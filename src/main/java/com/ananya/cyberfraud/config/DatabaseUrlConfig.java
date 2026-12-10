package com.ananya.cyberfraud.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.zaxxer.hikari.HikariDataSource;

/**
 * Hosting platforms (Render, Heroku, Railway) provide the database as one URL:
 * postgresql://user:password@host:port/dbname. Spring needs a JDBC URL plus separate
 * credentials, so when DATABASE_URL is set we convert it here.
 */
@Configuration
@ConditionalOnProperty(name = "DATABASE_URL")
public class DatabaseUrlConfig {

    @Bean
    DataSource dataSource(@Value("${DATABASE_URL}") String databaseUrl) {
        JdbcParts p = parse(databaseUrl);
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(p.jdbcUrl());
        ds.setUsername(p.user());
        ds.setPassword(p.password());
        ds.setMaximumPoolSize(5);
        return ds;
    }

    record JdbcParts(String jdbcUrl, String user, String password) {
    }

    static JdbcParts parse(String databaseUrl) {
        URI uri = URI.create(databaseUrl.trim());
        String[] userInfo = uri.getRawUserInfo() == null ? new String[] {"", ""} : uri.getRawUserInfo().split(":", 2);
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
        return new JdbcParts("jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getRawPath() + query,
                decode(userInfo[0]), userInfo.length > 1 ? decode(userInfo[1]) : "");
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }
}
