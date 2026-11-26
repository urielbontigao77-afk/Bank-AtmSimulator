package com.javabank.repository;

import com.javabank.exception.DatabaseException;
import com.javabank.model.Transaction;
import com.javabank.model.TransactionStatus;
import com.javabank.model.TransactionType;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC implementation of transaction persistence (prepared statements, try-with-resources). */
@Repository
public class TransactionRepository implements TransactionRepositoryInterface {

    private static final String SELECT =
        "SELECT t.transaction_id, t.reference_number, t.account_id, a.account_number, t.type, t.amount, " +
        "t.balance_after, t.status, t.description, t.related_account_id, t.created_at " +
        "FROM transactions t JOIN accounts a ON a.account_id = t.account_id ";
    private static final int SEARCH_LIMIT = 500;

    private final DataSource dataSource;

    public TransactionRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Runs on the caller's connection so it commits or rolls back together with the balance updates. */
    @Override
    public Transaction save(Connection tx, Transaction t) {
        String sql = "INSERT INTO transactions (reference_number, account_id, type, amount, balance_after, " +
                     "status, description, related_account_id, created_at) VALUES (?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = tx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getReferenceNumber());
            ps.setLong(2, t.getAccountId());
            ps.setString(3, t.getType().name());
            ps.setBigDecimal(4, t.getAmount());
            ps.setBigDecimal(5, t.getBalanceAfter());
            ps.setString(6, t.getStatus().name());
            ps.setString(7, t.getDescription());
            if (t.getRelatedAccountId() == null) ps.setNull(8, Types.INTEGER);
            else ps.setLong(8, t.getRelatedAccountId());
            ps.setString(9, t.getCreatedAt().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) t.setTransactionId(keys.getLong(1));
            }
            return t;
        } catch (SQLException e) {
            throw new DatabaseException("Could not record the transaction.", e);
        }
    }

    @Override
    public Optional<Transaction> findById(Long id) {
        List<Transaction> rows = query(SELECT + "WHERE t.transaction_id = ?", List.of(id));
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public List<Transaction> findByReference(String referenceNumber) {
        return query(SELECT + "WHERE t.reference_number = ? ORDER BY t.transaction_id", List.of(referenceNumber));
    }

    @Override
    public List<Transaction> findRecent(int limit) {
        return query(SELECT + "ORDER BY t.created_at DESC, t.transaction_id DESC LIMIT ?", List.of(limit));
    }

    /** Every filter is optional (null/blank = ignored). Values are always bound, never concatenated. */
    @Override
    public List<Transaction> search(String reference, String accountNumber, TransactionType type,
                                    LocalDate date, boolean newestFirst) {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (reference != null && !reference.isBlank()) {
            sql.append("AND UPPER(t.reference_number) LIKE ? ");
            params.add("%" + reference.trim().toUpperCase() + "%");
        }
        if (accountNumber != null && !accountNumber.isBlank()) {
            sql.append("AND a.account_number LIKE ? ");
            params.add("%" + accountNumber.trim() + "%");
        }
        if (type != null) {
            sql.append("AND t.type = ? ");
            params.add(type.name());
        }
        if (date != null) {
            sql.append("AND substr(t.created_at, 1, 10) = ? ");
            params.add(date.toString());
        }
        String dir = newestFirst ? "DESC" : "ASC";          // fixed whitelist, not user text
        sql.append("ORDER BY t.created_at ").append(dir).append(", t.transaction_id ").append(dir)
           .append(" LIMIT ").append(SEARCH_LIMIT);
        return query(sql.toString(), params);
    }

    // ---------- helpers ----------
    private List<Transaction> query(String sql, List<Object> params) {
        List<Transaction> result = new ArrayList<>();
        try (Connection con = dataSource.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load transactions.", e);
        }
        return result;
    }

    private Transaction map(ResultSet rs) throws SQLException {
        long related = rs.getLong("related_account_id");
        Long relatedId = rs.wasNull() ? null : related;
        return new Transaction(
            rs.getLong("transaction_id"), rs.getString("reference_number"),
            rs.getLong("account_id"), rs.getString("account_number"),
            TransactionType.valueOf(rs.getString("type")),
            new BigDecimal(rs.getString("amount")).setScale(2, RoundingMode.HALF_UP),
            new BigDecimal(rs.getString("balance_after")).setScale(2, RoundingMode.HALF_UP),
            TransactionStatus.valueOf(rs.getString("status")),
            rs.getString("description"), relatedId,
            LocalDateTime.parse(rs.getString("created_at")));
    }
}
