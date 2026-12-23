package com.devbridge.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;

public final class JpaUtil {

    private static final String PERSISTENCE_UNIT = "devbridgePU";
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/devbridge_db";
    private static final String DEFAULT_USER = "postgres";
    private static final String DEFAULT_PASSWORD = "";

    private static EntityManagerFactory entityManagerFactory;

    private JpaUtil() {
    }

    public static EntityManager createEntityManager() {
        return getEntityManagerFactory().createEntityManager();
    }

    public static void shutdown() {
        if (entityManagerFactory != null && entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
        }
    }

    private static synchronized EntityManagerFactory getEntityManagerFactory() {
        if (entityManagerFactory == null || !entityManagerFactory.isOpen()) {
            entityManagerFactory = Persistence.createEntityManagerFactory(PERSISTENCE_UNIT, connectionProperties());
        }
        return entityManagerFactory;
    }

    private static Map<String, String> connectionProperties() {
        Map<String, String> properties = new HashMap<>();
        properties.put("jakarta.persistence.jdbc.url",
                configuredValue("devbridge.db.url", "DEVBRIDGE_DB_URL", DEFAULT_URL));
        properties.put("jakarta.persistence.jdbc.user",
                configuredValue("devbridge.db.user", "DEVBRIDGE_DB_USER", DEFAULT_USER));
        properties.put("jakarta.persistence.jdbc.password",
                configuredValue("devbridge.db.password", "DEVBRIDGE_DB_PASSWORD", DEFAULT_PASSWORD));
        return properties;
    }

    private static String configuredValue(String propertyName, String envName, String fallback) {
        String property = System.getProperty(propertyName);
        if (property != null && !property.isBlank()) {
            return property;
        }

        String env = System.getenv(envName);
        if (env != null && !env.isBlank()) {
            return env;
        }

        return fallback;
    }
}
