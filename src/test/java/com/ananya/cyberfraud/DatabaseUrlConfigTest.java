package com.ananya.cyberfraud;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.ananya.cyberfraud.config.DatabaseUrlConfigAccess;

class DatabaseUrlConfigTest {

    @Test
    void convertsRenderStyleUrl() {
        String[] p = DatabaseUrlConfigAccess.parse("postgresql://fraud_user:p%40ss:w0rd@dpg-abc-a/fraud_db");
        assertThat(p[0]).isEqualTo("jdbc:postgresql://dpg-abc-a:5432/fraud_db");
        assertThat(p[1]).isEqualTo("fraud_user");
        assertThat(p[2]).isEqualTo("p@ss:w0rd");
    }

    @Test
    void keepsPortAndQuery() {
        String[] p = DatabaseUrlConfigAccess.parse("postgres://u:pw@host.example.com:6543/db?sslmode=require");
        assertThat(p[0]).isEqualTo("jdbc:postgresql://host.example.com:6543/db?sslmode=require");
    }
}
