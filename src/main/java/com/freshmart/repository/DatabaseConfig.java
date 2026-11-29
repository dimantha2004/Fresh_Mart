package com.freshmart.repository;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * MySQL connection settings, read from db.properties in the working directory. A JVM option
 * (-Ddb.url, -Ddb.user, -Ddb.password) overrides the file. The password is never in the source code.
 */
public record DatabaseConfig(String url, String user, String password) {

    public static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/freshmart?createDatabaseIfNotExist=true";

    public static DatabaseConfig load() {
        Properties file = new Properties();
        Path path = Path.of("db.properties");
        if (Files.exists(path)) {
            try (Reader in = Files.newBufferedReader(path)) {
                file.load(in);
            } catch (IOException e) {
                throw new UncheckedIOException("Could not read db.properties", e);
            }
        }
        return new DatabaseConfig(setting(file, "db.url", DEFAULT_URL), setting(file, "db.user", "root"),
                setting(file, "db.password", ""));
    }

    private static String setting(Properties file, String key, String fallback) {
        return System.getProperty(key, file.getProperty(key, fallback));
    }

    /** The same server and login, using another database name. */
    public DatabaseConfig withSchema(String schema) {
        return new DatabaseConfig(url.replaceFirst("(//[^/]+/)[^?]*", "$1" + schema), user, password);
    }

    @Override
    public String toString() { return url + " as " + user; } // never print the password
}
