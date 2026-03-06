package com.oceanview.app.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Singleton DB connection factory (simple, assignment-friendly). */
public class Db {
    private static Db instance;
    private final String url;
    private final String user;
    private final String password;

    private Db(String url, String user, String password) {
        this.url = url; this.user = user; this.password = password;
    }

    public static synchronized Db init(Config cfg) {
        if (instance == null) {
            instance = new Db(cfg.get("db.url",""), cfg.get("db.user",""), cfg.get("db.password",""));
        }
        return instance;
    }

    public static Db get() {
        if (instance == null) throw new IllegalStateException("Db not initialized. Call Db.init(cfg) first.");
        return instance;
    }

    public Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Backward-compatible static helper.
     * Some older DAO code calls Db.connect() directly.
     */
    public static Connection connectStatic() throws SQLException {
        return Db.get().open();
    }

    // Alias name exactly as used in some versions: Db.connect()
    public static Connection connect() throws SQLException {
        return connectStatic();
    }
}
