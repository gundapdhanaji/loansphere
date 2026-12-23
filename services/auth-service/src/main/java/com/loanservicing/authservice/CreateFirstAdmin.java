package com.loanservicing.authservice;

import com.loanservicing.authservice.config.PasswordEncoderConfig;
import com.loanservicing.authservice.dto.LoginRequest;
import jakarta.validation.Validation;
import javax.swing.*;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.Arrays;
import java.util.Locale;

/**
 * Local study only. Put this under src/test/java/com/loanservicing/authservice.
 * Run main once from IntelliJ. This class has no startup hook or HTTP route.
 * It uses the existing Auth Service schema and BCrypt encoder.
 */
public final class CreateFirstAdmin {
    private static final String URL = "jdbc:postgresql://127.0.0.1:5432/loan_auth";
    private static final String TITLE = "First Admin | Local loan_auth";

    private CreateFirstAdmin() {}

    public static void main(String[] args) {
        JTextField dbUser = new JTextField("postgres", 32);
        JPasswordField dbPassword = new JPasswordField();
        JTextField email = new JTextField();
        JPasswordField password = new JPasswordField();
        JPasswordField repeat = new JPasswordField();
        Object[] fields = {
            "Use only your local study database at 127.0.0.1:5432/loan_auth.",
            "PostgreSQL username", dbUser,
            "PostgreSQL password", dbPassword,
            "New Admin email (use a separate inbox or alias you control)", email,
            "New application password (8 or more characters, up to 72 UTF-8 bytes)", password,
            "Repeat the new application password", repeat
        };
        int choice = JOptionPane.showConfirmDialog(null, fields, TITLE,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        char[] dbSecret = dbPassword.getPassword();
        char[] first = password.getPassword();
        char[] second = repeat.getPassword();
        dbPassword.setText("");
        password.setText("");
        repeat.setText("");
        String result;
        try {
            if (choice != JOptionPane.OK_OPTION) return;
            if (!Arrays.equals(first, second)) {
                throw new IllegalArgumentException("Passwords do not match. No changes made.");
            }
            String address = email.getText().strip().toLowerCase(Locale.ROOT);
            if (JOptionPane.showConfirmDialog(null,
                    "Create the first ADMIN for " + address + " in local loan_auth?",
                    TITLE, JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            try (Connection db = DriverManager.getConnection(URL, dbUser.getText().strip(), new String(dbSecret))) {
                result = create(db, address, first);
            }
        } catch (IllegalArgumentException e) {
            result = e.getMessage();
        } catch (SQLException e) {
            result = switch (String.valueOf(e.getSQLState())) {
                case "28P01", "28000" -> "Check the PostgreSQL username and password.";
                case "3D000", "42P01", "3F000" -> "Check loan_auth and the Auth Service Flyway migrations.";
                case "55P03" -> "The users table is busy. Try again in a moment.";
                case "23505" -> "That email is already registered. No account was changed.";
                default -> "Database error (SQL state " + e.getSQLState()
                        + "). Check the local database and account list before retrying.";
            };
        } finally {
            Arrays.fill(dbSecret, '\0');
            Arrays.fill(first, '\0');
            Arrays.fill(second, '\0');
        }
        JOptionPane.showMessageDialog(null, result, TITLE, JOptionPane.INFORMATION_MESSAGE);
    }

    // This method owns one fresh JDBC connection's transaction.
    static String create(Connection db, String rawEmail, char[] password) throws SQLException {
        String email = rawEmail.strip().toLowerCase(Locale.ROOT);
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            if (email.isBlank() || email.length() > 150 ||
                    !factory.getValidator().validateValue(LoginRequest.class, "email", email).isEmpty()) {
                throw new IllegalArgumentException("Enter a valid Admin email up to 150 characters.");
            }
        }
        CharBuffer input = CharBuffer.wrap(password);
        if (password.length < 8 || input.chars().allMatch(Character::isWhitespace)
                || StandardCharsets.UTF_8.encode(input.duplicate()).remaining() > 72) {
            throw new IllegalArgumentException("Use at least 8 characters and up to 72 UTF-8 bytes.");
        }
        String hash = new PasswordEncoderConfig().passwordEncoder().encode(input);
        db.setAutoCommit(false);
        try (Statement sql = db.createStatement()) {
            // Serialize simultaneous first-admin attempts, even when auth.users is empty.
            sql.execute("SET LOCAL lock_timeout = '5s'");
            sql.execute("LOCK TABLE auth.users IN SHARE ROW EXCLUSIVE MODE");
            try (var rows = sql.executeQuery("SELECT 1 FROM auth.users WHERE role = 'ADMIN' LIMIT 1")) {
                if (rows.next()) {
                    db.rollback();
                    return "An ADMIN already exists, possibly disabled. No changes made.";
                }
            }
            try (var insert = db.prepareStatement("""
                    INSERT INTO auth.users
                        (created_at, updated_at, version, email, enabled, password_hash, role)
                    VALUES (CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0, ?, TRUE, ?, 'ADMIN')
                    ON CONFLICT (lower(email)) DO NOTHING
                    """)) {
                insert.setString(1, email);
                insert.setString(2, hash);
                if (insert.executeUpdate() != 1) {
                    db.rollback();
                    return "That email is already registered. Use a separate Admin email. No changes made.";
                }
            }
            db.commit();
            return "ADMIN created. Sign in using the Auth Service login and verify-otp endpoints.";
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw e;
        }
    }
}
