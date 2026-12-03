package com.p2pchat.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Singleton konfigurasi aplikasi yang membaca src/main/resources/app.properties.
 */
public class AppConfig {

    private static AppConfig instance;
    private final Properties props = new Properties();

    private AppConfig() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("app.properties")) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException ignored) {}
    }

    public static synchronized AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    public String getAppTitle() {
        return props.getProperty("app.title", "Java True P2P Chat (E2EE)");
    }

    public int getDefaultLocalPort() {
        return getInt("default.local.port", 5000);
    }

    public String getDefaultPeerHost() {
        return props.getProperty("default.peer.host", "localhost");
    }

    public int getDefaultPeerPort() {
        return getInt("default.peer.port", 5001);
    }

    public int getConnectTimeoutMs() {
        return getInt("connect.timeout.ms", 4000);
    }

    private int getInt(String key, int def) {
        try {
            return Integer.parseInt(props.getProperty(key, String.valueOf(def)).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
