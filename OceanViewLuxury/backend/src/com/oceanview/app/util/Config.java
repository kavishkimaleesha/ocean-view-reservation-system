package com.oceanview.app.util;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

public class Config {
    private final Properties props;

    private Config(Properties props) { this.props = props; }

    public static Config load(String path) throws Exception {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(path)) { p.load(in); }
        return new Config(p);
    }

    public String get(String key, String def) { return props.getProperty(key, def); }

    public int getInt(String key, int def) {
        try { return Integer.parseInt(get(key, String.valueOf(def))); }
        catch (Exception e) { return def; }
    }
}
