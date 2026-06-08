import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.Map;


public class MainApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            DBManager.initializeDatabase();
            new LoginFrame();
        });
    }

    // ---------- Login & Register Frame ----------
    static class LoginFrame extends JFrame {
        JTextField userField;
        JPasswordField passField;

        public LoginFrame() {
            setTitle("Expense Manager - Login");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(420, 260);
            setLocationRelativeTo(null);
            setLayout(new BorderLayout(8,8));

            JPanel top = new JPanel(new GridLayout(2,1));
            JLabel title = new JLabel("Personal Expense Manager", SwingConstants.CENTER);
            title.setFont(title.getFont().deriveFont(18f));
            top.add(title);
            top.add(new JLabel("Please login or register", SwingConstants.CENTER));
            add(top, BorderLayout.NORTH);

            JPanel form = new JPanel(new GridBagLayout());
            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(6,6,6,6);
            g.fill = GridBagConstraints.HORIZONTAL;

            g.gridx = 0; g.gridy = 0; form.add(new JLabel("Username:"), g);
            userField = new JTextField(18); g.gridx = 1; form.add(userField, g);

            g.gridx = 0; g.gridy = 1; form.add(new JLabel("Password:"), g);
            passField = new JPasswordField(18); g.gridx = 1; form.add(passField, g);

            add(form, BorderLayout.CENTER);

            JPanel buttons = new JPanel();
            JButton loginBtn = new JButton("Login");
            JButton regBtn = new JButton("Register");
            buttons.add(loginBtn);
            buttons.add(regBtn);
            add(buttons, BorderLayout.SOUTH);

            loginBtn.addActionListener(e -> doLogin());
            regBtn.addActionListener(e -> openRegister());

            setVisible(true);
        }

        private void doLogin() {
            String u = userField.getText().trim();
            String p = new String(passField.getPassword());
            if (u.isEmpty() || p.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Enter username & password.");
                return;
            }
            int id = UserManager.loginUser(u, p);
            if (id != -1) {
                // open dashboard
                new DashboardFrame(id);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid credentials.");
            }
        }

        private void openRegister() {
            new RegisterDialog(this);
        }
    }

    // ---------- Register Dialog ----------
    static class RegisterDialog extends JDialog {
        public RegisterDialog(JFrame owner) {
            super(owner, "Register", true);
            setSize(380, 220);
            setLocationRelativeTo(owner);
            setLayout(new BorderLayout(6,6));

            JPanel form = new JPanel(new GridBagLayout());
            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(6,6,6,6);
            g.fill = GridBagConstraints.HORIZONTAL;

            g.gridx=0; g.gridy=0; form.add(new JLabel("Username:"), g);
            JTextField userField = new JTextField(16); g.gridx=1; form.add(userField, g);

            g.gridx=0; g.gridy=1; form.add(new JLabel("Password:"), g);
            JPasswordField passField = new JPasswordField(16); g.gridx=1; form.add(passField, g);

            add(form, BorderLayout.CENTER);

            JPanel buttons = new JPanel();
            JButton create = new JButton("Create");
            JButton cancel = new JButton("Cancel");
            buttons.add(create); buttons.add(cancel);
            add(buttons, BorderLayout.SOUTH);

            create.addActionListener(e -> {
                String u = userField.getText().trim();
                String p = new String(passField.getPassword());
                if (u.isEmpty() || p.isEmpty()) { JOptionPane.showMessageDialog(this, "Fill both fields."); return; }
                boolean ok = UserManager.registerUser(u, p);
                if (ok) {
                    JOptionPane.showMessageDialog(this, "Registered. You can now log in.");
                    dispose();
                } else {
                    int ans = JOptionPane.showConfirmDialog(this, "Username exists. Try a different one?", "Duplicate", JOptionPane.YES_NO_OPTION);
                    if (ans != JOptionPane.YES_OPTION) dispose();
                }
            });

            cancel.addActionListener(e -> dispose());

            setVisible(true);
        }
    }

    // ---------- Dashboard Frame ----------
    static class DashboardFrame extends JFrame {
        private final int userId;
        private final DefaultTableModel tableModel;
        private final JTable table;

        public DashboardFrame(int userId) {
            this.userId = userId;
            setTitle("Expense Manager - Dashboard (User #" + userId + ")");
            setSize(900, 600);
            setLocationRelativeTo(null);
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setLayout(new BorderLayout(8,8));

            // Top bar
            JPanel top = new JPanel(new BorderLayout());
            JLabel lbl = new JLabel("Dashboard - User #" + userId);
            lbl.setFont(lbl.getFont().deriveFont(16f));
            top.add(lbl, BorderLayout.WEST);
            JButton logout = new JButton("Logout");
            logout.addActionListener(e -> { new LoginFrame(); dispose(); });
            top.add(logout, BorderLayout.EAST);
            add(top, BorderLayout.NORTH);

            // Table center
            String[] cols = {"ID","Category","Amount","Date","Note"};
            tableModel = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            table = new JTable(tableModel);
            add(new JScrollPane(table), BorderLayout.CENTER);

            // Right controls
            JPanel right = new JPanel();
            right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
            right.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

            JButton addBtn = new JButton("Add Expense");
            JButton refreshBtn = new JButton("Refresh");
            JButton deleteBtn = new JButton("Delete Selected");
            JButton sumBtn = new JButton("Category Summary");
            JButton monthBtn = new JButton("Monthly Summary");

            addBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            refreshBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            deleteBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            sumBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            monthBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

            right.add(addBtn); right.add(Box.createVerticalStrut(8));
            right.add(refreshBtn); right.add(Box.createVerticalStrut(8));
            right.add(deleteBtn); right.add(Box.createVerticalStrut(8));
            right.add(sumBtn); right.add(Box.createVerticalStrut(8));
            right.add(monthBtn);

            add(right, BorderLayout.EAST);

            // actions
            addBtn.addActionListener(e -> new AddExpenseDialog(this, userId, this::reloadTable));
            refreshBtn.addActionListener(e -> reloadTable());
            deleteBtn.addActionListener(e -> deleteSelected());
            sumBtn.addActionListener(e -> showCategorySummary());
            monthBtn.addActionListener(e -> showMonthlySummary());

            // initial load
            reloadTable();
            setVisible(true);
        }

        private void reloadTable() {
            tableModel.setRowCount(0);
            List<ExpenseManager.Expense> rows = ExpenseManager.getExpenses(userId);
            for (ExpenseManager.Expense ex : rows) {
                tableModel.addRow(new Object[] { ex.id, ex.category, String.format("₹%.2f", ex.amount), ex.date.toString(), ex.description });
            }
        }

        private void deleteSelected() {
            int r = table.getSelectedRow();
            if (r == -1) { JOptionPane.showMessageDialog(this, "Select a row to delete."); return; }
            int id = (int) tableModel.getValueAt(r, 0);
            int ok = JOptionPane.showConfirmDialog(this, "Delete expense ID " + id + "?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                boolean success = ExpenseManager.deleteExpense(userId, id);
                if (success) { JOptionPane.showMessageDialog(this, "Deleted."); reloadTable(); }
                else JOptionPane.showMessageDialog(this, "Delete failed or not permitted.");
            }
        }

        private void showCategorySummary() {
            Map<String, Double> m = ExpenseManager.getCategorySummary(userId);
            if (m.isEmpty()) { JOptionPane.showMessageDialog(this, "No data."); return; }
            StringBuilder sb = new StringBuilder();
            m.forEach((k,v) -> sb.append(String.format("%s : ₹%.2f%n", k, v)));
            var max = m.entrySet().stream().max(Map.Entry.comparingByValue());
            max.ifPresent(e -> sb.append("\nSuggestion: Reduce spending in ").append(e.getKey()));
            JTextArea ta = new JTextArea(sb.toString());
            ta.setEditable(false);
            JOptionPane.showMessageDialog(this, new JScrollPane(ta), "Category Summary", JOptionPane.INFORMATION_MESSAGE);
        }

        private void showMonthlySummary() {
            Map<String, Double> m = ExpenseManager.getMonthlySummary(userId);
            if (m.isEmpty()) { JOptionPane.showMessageDialog(this, "No data."); return; }
            StringBuilder sb = new StringBuilder();
            m.forEach((k,v) -> sb.append(String.format("%s : ₹%.2f%n", k, v)));
            JTextArea ta = new JTextArea(sb.toString());
            ta.setEditable(false);
            JOptionPane.showMessageDialog(this, new JScrollPane(ta), "Monthly Summary", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // ---------- AddExpenseDialog ----------
    static class AddExpenseDialog extends JDialog {
        public AddExpenseDialog(JFrame owner, int userId, Runnable onAdded) {
            super(owner, "Add Expense", true);
            setSize(420, 320);
            setLocationRelativeTo(owner);
            setLayout(new BorderLayout(6,6));

            JPanel form = new JPanel(new GridBagLayout());
            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(8,8,8,8);
            g.fill = GridBagConstraints.HORIZONTAL;

            g.gridx=0; g.gridy=0; form.add(new JLabel("Category:"), g);
            JTextField catField = new JTextField(18); g.gridx=1; form.add(catField, g);

            g.gridx=0; g.gridy=1; form.add(new JLabel("Amount (e.g., 250.50):"), g);
            JTextField amtField = new JTextField(18); g.gridx=1; form.add(amtField, g);

            g.gridx=0; g.gridy=2; form.add(new JLabel("Date (YYYY-MM-DD) [optional]:"), g);
            JTextField dateField = new JTextField(18); g.gridx=1; form.add(dateField, g);

            g.gridx=0; g.gridy=3; form.add(new JLabel("Note:"), g);
            JTextArea noteArea = new JTextArea(4,18); g.gridx=1; form.add(new JScrollPane(noteArea), g);

            add(form, BorderLayout.CENTER);

            JPanel buttons = new JPanel();
            JButton addBtn = new JButton("Add");
            JButton cancel = new JButton("Cancel");
            buttons.add(addBtn); buttons.add(cancel);
            add(buttons, BorderLayout.SOUTH);

            addBtn.addActionListener(e -> {
                String cat = catField.getText().trim();
                String amtStr = amtField.getText().trim();
                String dateStr = dateField.getText().trim();
                String note = noteArea.getText().trim();
                if (cat.isEmpty() || amtStr.isEmpty()) { JOptionPane.showMessageDialog(this, "Category & amount required."); return; }
                try {
                    double amt = Double.parseDouble(amtStr);
                    boolean ok = ExpenseManager.addExpense(userId, cat, amt, note, dateStr.isBlank() ? null : dateStr);
                    if (ok) {
                        JOptionPane.showMessageDialog(this, "Expense added.");
                        onAdded.run();
                        dispose();
                    } else JOptionPane.showMessageDialog(this, "Failed to add expense.");
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Invalid amount format.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
                }
            });

            cancel.addActionListener(e -> dispose());

            setVisible(true);
        }
    }
}
