package com.ananya.cyberfraud.config;

/** Test helper exposing the package-private URL parser. */
public final class DatabaseUrlConfigAccess {

    private DatabaseUrlConfigAccess() {
    }

    public static String[] parse(String url) {
        DatabaseUrlConfig.JdbcParts p = DatabaseUrlConfig.parse(url);
        return new String[] {p.jdbcUrl(), p.user(), p.password()};
    }
}
