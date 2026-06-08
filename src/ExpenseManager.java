import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * ExpenseManager: add/view/delete/summarize encrypted expenses.
 * Stored fields encrypted: category, amount (as string), description.
 * Date stored unencrypted (DATE).
 */
public class ExpenseManager {

    // Expense POJO
    public static class Expense {
        public final int id;
        public final String category;
        public final double amount;
        public final String description;
        public final Date date;

        public Expense(int id, String category, double amount, String description, Date date) {
            this.id = id; this.category = category; this.amount = amount; this.description = description; this.date = date;
        }
    }

    // add expense (dateStr format "YYYY-MM-DD" or empty/null -> use current date)
    public static boolean addExpense(int userId, String category, double amount, String description, String dateStr) {
        String sql = "INSERT INTO expenses(user_id, category, amount, description, date) VALUES(?, ?, ?, ?, ?)";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setString(2, DBManager.encrypt(category));
            ps.setString(3, DBManager.encrypt(String.valueOf(amount)));
            ps.setString(4, DBManager.encrypt(description == null ? "" : description));

            if (dateStr == null || dateStr.isBlank()) {
                ps.setDate(5, Date.valueOf(LocalDate.now()));
            } else {
                ps.setDate(5, Date.valueOf(LocalDate.parse(dateStr)));
            }

            ps.executeUpdate();
            return true;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // fetch decrypted expenses for a user
    public static List<Expense> getExpenses(int userId) {
        List<Expense> list = new ArrayList<>();
        String sql = "SELECT id, category, amount, description, date FROM expenses WHERE user_id=? ORDER BY id DESC";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String cat = DBManager.decrypt(rs.getString("category"));
                    double amt = Double.parseDouble(DBManager.decrypt(rs.getString("amount")));
                    String desc = DBManager.decrypt(rs.getString("description"));
                    Date date = rs.getDate("date");
                    list.add(new Expense(id, cat, amt, desc, date));
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    // delete expense (only if belongs to user)
    public static boolean deleteExpense(int userId, int expenseId) {
        String sql = "DELETE FROM expenses WHERE id=? AND user_id=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, expenseId);
            ps.setInt(2, userId);
            int affected = ps.executeUpdate();
            return affected > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // category-wise totals (decrypted)
    public static Map<String, Double> getCategorySummary(int userId) {
        Map<String, Double> map = new HashMap<>();
        for (Expense e : getExpenses(userId)) {
            map.merge(e.category, e.amount, Double::sum);
        }
        return map;
    }

    // monthly summary keyed by "YYYY-MM"
    public static Map<String, Double> getMonthlySummary(int userId) {
        Map<String, Double> map = new HashMap<>();
        for (Expense e : getExpenses(userId)) {
            String key = String.format("%d-%02d", e.date.toLocalDate().getYear(), e.date.toLocalDate().getMonthValue());
            map.merge(key, e.amount, Double::sum);
        }
        return map;
    }
}
