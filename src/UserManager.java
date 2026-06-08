import java.sql.*;

/**
 * UserManager: register & login using SHA-256 hashed passwords.
 */
public class UserManager {

    // returns true if registered; false if username exists or error
    public static boolean registerUser(String username, String password) {
    username = username.trim();
    password = password.trim();

    try (Connection conn = DBManager.getConnection()) {
        System.out.println("🔗 Connected to DB: " + conn.getCatalog());

        String sql = "INSERT INTO users (username, password) VALUES (?, ?)";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, username);
        ps.setString(2, DBManager.hashPassword(password));

        int rows = ps.executeUpdate();
        System.out.println("✅ Rows inserted: " + rows);
        return true;

    } catch (SQLException e) {
        System.out.println(" SQL Error during registration: " + e.getMessage());
        e.printStackTrace();
        return false;
    }
}

    // returns user id or -1 if invalid
    public static int loginUser(String username, String password) {
        String hashed = DBManager.hashPassword(password);
        String sql = "SELECT id FROM users WHERE username=? AND password=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, hashed);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("id");
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return -1;
    }
}
