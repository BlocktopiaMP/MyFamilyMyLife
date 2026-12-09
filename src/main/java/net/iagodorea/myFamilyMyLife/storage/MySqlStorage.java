package net.iagodorea.myFamilyMyLife.storage;

import java.sql.*;
import java.util.Properties;

public final class MySqlStorage implements FamilyStorage {
    private final String url;
    private final Properties properties = new Properties();
    public MySqlStorage(String url, String user, String password) throws Exception {
        this.url = url;
        properties.setProperty("user", user);
        properties.setProperty("password", password);
        properties.setProperty("connectTimeout", "5000");
        properties.setProperty("socketTimeout", "10000");
        Class.forName("com.mysql.cj.jdbc.Driver");
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS mfml_snapshot (id INT PRIMARY KEY, payload LONGTEXT NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        }
    }
    private Connection connect() throws SQLException { return DriverManager.getConnection(url, properties); }
    public String read() throws SQLException {
        try (Connection c = connect(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT payload FROM mfml_snapshot WHERE id=1")) {
            return r.next() ? r.getString(1) : "";
        }
    }
    public void write(String snapshot) throws SQLException {
        try (Connection c = connect(); PreparedStatement s = c.prepareStatement(
                "INSERT INTO mfml_snapshot (id,payload) VALUES (1,?) ON DUPLICATE KEY UPDATE payload=?")) {
            s.setString(1, snapshot);
            s.setString(2, snapshot);
            s.executeUpdate();
        }
    }
}
