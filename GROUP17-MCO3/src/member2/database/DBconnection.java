package member2.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.io.FileInputStream;
import java.io.IOException;

public class DBconnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/G17_maternal";

    public static Connection getConnection() throws SQLException {

        Properties config = new Properties();

        try (FileInputStream file =
                     new FileInputStream("db.properties")) {

            config.load(file);

        } catch (IOException e) {
            throw new SQLException("Could not load member2.database configuration.", e);
        }

        String user = config.getProperty("db.user");
        String password = config.getProperty("db.password");

        return DriverManager.getConnection(URL, user, password);
    }
}