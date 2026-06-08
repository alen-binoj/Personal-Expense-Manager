import java.sql.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

/**
 * DBManager: connection, DB & table auto-creation, SHA-256 hashing, AES encrypt/decrypt.
 */
public class DBManager {
    private static final String DB_NAME = "expense_manager";
    private static final String USER = "root";        // change to your MySQL username
    private static final String PASSWORD = "alen";    // change to your MySQL password

    // Corrected JDBC URL: database name BEFORE query parameters
    private static final String URL = "jdbc:mysql://localhost:3306/" + DB_NAME
            + "?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC";

    // AES key (16 bytes for AES-128). Prefer to set env var EXP_MASTER_KEY.
    private static final String SECRET_KEY = System.getenv().getOrDefault("EXP_MASTER_KEY", "MySecretKey12345");

    // Get a connection to the database
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // Initialize database and tables
    public static void initializeDatabase() {
        try (Connection conn = DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC", 
                USER, PASSWORD);
             Statement s = conn.createStatement()) {

            s.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
            s.executeUpdate("USE " + DB_NAME);

            // users table
            s.executeUpdate(
                "CREATE TABLE IF NOT EXISTS users (" +
                " id INT AUTO_INCREMENT PRIMARY KEY," +
                " username VARCHAR(50) UNIQUE," +
                " password VARCHAR(255)" +
                ")"
            );

            // expenses table: category, amount, description stored encrypted as base64 string (VARCHAR)
            s.executeUpdate(
                "CREATE TABLE IF NOT EXISTS expenses (" +
                " id INT AUTO_INCREMENT PRIMARY KEY," +
                " user_id INT," +
                " category VARCHAR(255)," +  // encrypted base64
                " amount VARCHAR(255)," +    // encrypted base64
                " description TEXT," +       // encrypted base64
                " date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," + // unencrypted
                " FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE" +
                ")"
            );

            System.out.println("✅ Database initialized/checked.");
        } catch (SQLException ex) {
            ex.printStackTrace();
            throw new RuntimeException("Failed to init DB: " + ex.getMessage(), ex);
        }
    }

    // SHA-256 hash -> hex
    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(password.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new RuntimeException("SHA-256 not supported", ex);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    // AES encrypt (returns base64)
    public static String encrypt(String plain) {
        if (plain == null) return null;
        try {
            SecretKeySpec key = new SecretKeySpec(SECRET_KEY.getBytes("UTF-8"), "AES");
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] ct = cipher.doFinal(plain.getBytes("UTF-8"));
            return Base64.getEncoder().encodeToString(ct);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    // AES decrypt (input base64)
    public static String decrypt(String base64) {
        if (base64 == null) return "";
        try {
            SecretKeySpec key = new SecretKeySpec(SECRET_KEY.getBytes("UTF-8"), "AES");
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, key);
            byte[] pt = cipher.doFinal(Base64.getDecoder().decode(base64));
            return new String(pt, "UTF-8");
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
