package com.javabank.repository;

import com.javabank.exception.DatabaseException;
import com.javabank.model.*;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** JDBC aggregate queries. All figures come straight from the stored records. */
@Repository
public class ReportRepository implements ReportRepositoryInterface {

    private final DataSource dataSource;

    public ReportRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Map<AccountStatus, AccountAggregate> accountAggregatesByStatus() {
        Map<AccountStatus, AccountAggregate> result = new EnumMap<>(AccountStatus.class);
        String sql = "SELECT status, COUNT(*), COALESCE(ROUND(SUM(balance), 2), 0) FROM accounts GROUP BY status";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next())
                result.put(AccountStatus.valueOf(rs.getString(1)), new AccountAggregate(rs.getLong(2), money(rs, 3)));
        } catch (SQLException e) {
            throw new DatabaseException("Could not load account statistics.", e);
        }
        for (AccountStatus s : AccountStatus.values()) result.putIfAbsent(s, AccountAggregate.EMPTY);
        return result;
    }

    @Override
    public Map<AccountType, AccountAggregate> accountAggregatesByType() {
        Map<AccountType, AccountAggregate> result = new EnumMap<>(AccountType.class);
        String sql = "SELECT account_type, COUNT(*), COALESCE(ROUND(SUM(balance), 2), 0) FROM accounts GROUP BY account_type";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next())
                result.put(AccountType.valueOf(rs.getString(1)), new AccountAggregate(rs.getLong(2), money(rs, 3)));
        } catch (SQLException e) {
            throw new DatabaseException("Could not load account statistics.", e);
        }
        for (AccountType t : AccountType.values()) result.putIfAbsent(t, AccountAggregate.EMPTY);
        return result;
    }

    @Override
    public Map<TransactionType, TransactionAggregate> transactionAggregates(LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder(
            "SELECT type, COUNT(*), COALESCE(ROUND(SUM(amount), 2), 0) FROM transactions WHERE status = 'COMPLETED' ");
        List<String> params = new ArrayList<>();
        if (from != null) { sql.append("AND substr(created_at, 1, 10) >= ? "); params.add(from.toString()); }
        if (to != null)   { sql.append("AND substr(created_at, 1, 10) <= ? "); params.add(to.toString()); }
        sql.append("GROUP BY type");

        Map<TransactionType, TransactionAggregate> result = new EnumMap<>(TransactionType.class);
        try (Connection con = dataSource.getConnection(); PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setString(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    result.put(TransactionType.valueOf(rs.getString(1)),
                               new TransactionAggregate(rs.getLong(2), money(rs, 3)));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load transaction statistics.", e);
        }
        for (TransactionType t : TransactionType.values()) result.putIfAbsent(t, TransactionAggregate.EMPTY);
        return result;
    }

    private static BigDecimal money(ResultSet rs, int column) throws SQLException {
        return new BigDecimal(rs.getString(column)).setScale(2, RoundingMode.HALF_UP);
    }
}
