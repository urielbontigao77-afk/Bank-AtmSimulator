package com.javabank.repository;

import com.javabank.exception.DatabaseException;
import com.javabank.exception.DuplicateAccountException;
import com.javabank.model.*;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of account persistence. Uses prepared statements only,
 * try-with-resources for every connection/statement, and never leaks SQL details
 * to the caller (everything is wrapped in DatabaseException).
 */
@Repository
public class AccountRepository implements AccountRepositoryInterface {

    private static final String SELECT =
        "SELECT a.account_id, a.account_number, a.account_type, a.balance, a.status, a.created_at, " +
        "c.customer_id, c.full_name, c.email, c.phone, c.address, c.created_at AS customer_created " +
        "FROM accounts a JOIN customers c ON c.customer_id = a.customer_id ";

    private final DataSource dataSource;

    public AccountRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Inserts the customer and the account atomically (one DB transaction). */
    @Override
    public BankAccount save(BankAccount account) {
        try (Connection con = dataSource.getConnection()) {
            con.setAutoCommit(false);
            try {
                Customer c = account.getCustomer();
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO customers (full_name, email, phone, address, created_at) VALUES (?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, c.getFullName());
                    ps.setString(2, c.getEmail());
                    ps.setString(3, c.getPhone());
                    ps.setString(4, c.getAddress());
                    ps.setString(5, c.getCreatedAt().toString());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        c.setCustomerId(keys.getLong(1));
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO accounts (account_number, customer_id, account_type, balance, status, created_at) " +
                        "VALUES (?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, account.getAccountNumber());
                    ps.setLong(2, c.getCustomerId());
                    ps.setString(3, account.getAccountType().name());
                    ps.setBigDecimal(4, account.getBalance());
                    ps.setString(5, account.getStatus().name());
                    ps.setString(6, account.getCreatedAt().toString());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        account.setAccountId(keys.getLong(1));
                    }
                }
                con.commit();
                return account;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            if (isUniqueViolation(e)) throw new DuplicateAccountException();
            throw new DatabaseException("Could not save the account.", e);
        }
    }

    @Override
    public void updateCustomer(BankAccount account) {
        Customer c = account.getCustomer();
        String sql = "UPDATE customers SET full_name=?, email=?, phone=?, address=? WHERE customer_id=?";
        try (Connection con = dataSource.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getFullName());
            ps.setString(2, c.getEmail());
            ps.setString(3, c.getPhone());
            ps.setString(4, c.getAddress());
            ps.setLong(5, c.getCustomerId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Could not update the account.", e);
        }
    }

    @Override
    public void updateStatus(Long accountId, String status) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE accounts SET status=? WHERE account_id=?")) {
            ps.setString(1, status);
            ps.setLong(2, accountId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Could not change the account status.", e);
        }
    }

    /** Uses the caller's connection so a transfer can update both balances in one DB transaction. */
    @Override
    public void updateBalance(Connection tx, BankAccount account) {
        try (PreparedStatement ps = tx.prepareStatement("UPDATE accounts SET balance=? WHERE account_id=?")) {
            ps.setBigDecimal(1, account.getBalance());
            ps.setLong(2, account.getAccountId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Could not update the balance.", e);
        }
    }

    @Override
    public Optional<BankAccount> findById(Long accountId) {
        try (Connection con = dataSource.getConnection()) {
            return findById(con, accountId);
        } catch (SQLException e) {
            throw new DatabaseException("Could not load the account.", e);
        }
    }

    @Override
    public Optional<BankAccount> findById(Connection tx, Long accountId) {
        try (PreparedStatement ps = tx.prepareStatement(SELECT + "WHERE a.account_id = ?")) {
            ps.setLong(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load the account.", e);
        }
    }

    @Override
    public Optional<BankAccount> findByAccountNumber(String accountNumber) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE a.account_number = ?")) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load the account.", e);
        }
    }

    @Override
    public List<BankAccount> findAll() {
        return query(SELECT + "ORDER BY a.account_id DESC");
    }

    @Override
    public List<BankAccount> search(String keyword) {
        String like = "%" + keyword.trim().toLowerCase() + "%";
        return query(SELECT + "WHERE LOWER(a.account_number) LIKE ? OR LOWER(c.full_name) LIKE ? " +
                     "ORDER BY a.account_id DESC", like, like);
    }

    @Override
    public boolean existsByAccountNumber(String accountNumber) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT 1 FROM accounts WHERE account_number = ?")) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not check the account number.", e);
        }
    }

    // ---------- helpers ----------
    private List<BankAccount> query(String sql, String... params) {
        List<BankAccount> result = new ArrayList<>();
        try (Connection con = dataSource.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setString(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load accounts.", e);
        }
        return result;
    }

    private BankAccount map(ResultSet rs) throws SQLException {
        Customer customer = new Customer(
            rs.getLong("customer_id"), rs.getString("full_name"), rs.getString("email"),
            rs.getString("phone"), rs.getString("address"),
            LocalDateTime.parse(rs.getString("customer_created")));
        BigDecimal balance = new BigDecimal(rs.getString("balance"));
        return AccountFactory.create(
            AccountType.valueOf(rs.getString("account_type")), rs.getLong("account_id"),
            rs.getString("account_number"), customer, balance,
            AccountStatus.valueOf(rs.getString("status")),
            LocalDateTime.parse(rs.getString("created_at")));
    }

    private static boolean isUniqueViolation(SQLException e) {
        String m = e.getMessage();
        return m != null && m.toUpperCase().contains("UNIQUE");
    }
}
