package com.lmgbgpatr.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.sql.Timestamp;

import javax.sql.DataSource;

import com.lmgbgpatr.dao.config.DatabaseConfig;
import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.dto.TransactionType;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.User;
import com.lmgbgpatr.model.Transaction;


public class TransactionDAO implements DataAccessObject<Transaction> {
    private final DataSource dataSource;

    public TransactionDAO() {
        this.dataSource = DatabaseConfig.getDataSource();
    }

    public TransactionDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Transaction getByID(int id) {
        ZoneOffset systemZoneOffset = ZoneId.systemDefault().getRules().getOffset(Instant.now());
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM transactions WHERE transactions.id = ?"
            );
            st.setInt(1, id);
            ResultSet rs = st.executeQuery();
            if (rs.next()) {
                return new Transaction(
                    rs.getInt("id"),
                    rs.getInt("orgid"),
                    rs.getInt("destId"),
                    rs.getBigDecimal("amount"),
                    TransactionType.valueOf(rs.getString("type")),
                    rs.getTimestamp("timestamp").toLocalDateTime().atOffset(systemZoneOffset)
                );
            }
        } catch (SQLException e) {}

        return null;
    }

    /**
     * Retrieves all txs where id matches either the orgid OR the destid.
     * @param id - Account id
     * @return List of matching txs
     */
    public List<Transaction> getByAccountIDs(int id) {
        List<Transaction> transactionList = new ArrayList<>();
        ZoneOffset systemZoneOffset = ZoneId.systemDefault().getRules().getOffset(Instant.now());
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM transactions " +
                "WHERE orgid = ? OR destid = ?"
            );
            st.setInt(1, id);
            st.setInt(2, id);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                transactionList.add(
                    new Transaction(
                    rs.getInt("id"),
                    rs.getInt("orgid"),
                    rs.getInt("destId"),
                    rs.getBigDecimal("amount"),
                    TransactionType.valueOf(rs.getString("type")),
                    rs.getTimestamp("timestamp").toLocalDateTime().atOffset(systemZoneOffset)
                ));
            }
        } catch (SQLException e) {}

        return transactionList;
    }

    public List<Transaction> getByAccountIDs(Integer... ids) {
        List<Transaction> transactionList = new ArrayList<>();
        ZoneOffset systemZoneOffset = ZoneId.systemDefault().getRules().getOffset(Instant.now());
        try (Connection conn = dataSource.getConnection()) {
            for (int id : ids) {
                PreparedStatement st = conn.prepareStatement(
                    "SELECT * FROM transactions " +
                    "WHERE orgid = ? OR destid = ?"
                );
                st.setInt(1, id);
                st.setInt(2, id);
                ResultSet rs = st.executeQuery();
                while (rs.next()) {
                    transactionList.add(
                        new Transaction(
                        rs.getInt("id"),
                        rs.getInt("orgid"),
                        rs.getInt("destId"),
                        rs.getBigDecimal("amount"),
                        TransactionType.valueOf(rs.getString("type")),
                        rs.getTimestamp("timestamp").toLocalDateTime().atOffset(systemZoneOffset)
                    ));
                }
            }
        } catch (SQLException e) {}

        return transactionList;
    }
    
    public List<Transaction> getByOrgID(int orgid) {
        List<Transaction> transactionList = new ArrayList<>();
        ZoneOffset systemZoneOffset = ZoneId.systemDefault().getRules().getOffset(Instant.now());
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM transactions WHERE transactions.orgid = ?"
            );
            st.setInt(1, orgid);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                transactionList.add(
                    new Transaction(
                    rs.getInt("id"),
                    rs.getInt("orgid"),
                    rs.getInt("destId"),
                    rs.getBigDecimal("amount"),
                    TransactionType.valueOf(rs.getString("type")),
                    rs.getTimestamp("timestamp").toLocalDateTime().atOffset(systemZoneOffset)
                ));
            }
        } catch (SQLException e) {}

        return transactionList;
    }

    public List<Transaction> getByDestID(int destid) {
        List<Transaction> transactionList = new ArrayList<>();
        ZoneOffset systemZoneOffset = ZoneId.systemDefault().getRules().getOffset(Instant.now());
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM transactions WHERE transactions.destid = ?"
            );
            st.setInt(1, destid);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                transactionList.add(
                    new Transaction(
                    rs.getInt("id"),
                    rs.getInt("orgid"),
                    rs.getInt("destId"),
                    rs.getBigDecimal("amount"),
                    TransactionType.valueOf(rs.getString("type")),
                    rs.getTimestamp("timestamp").toLocalDateTime().atOffset(systemZoneOffset)
                ));
            }
        } catch (SQLException e) {}

        return transactionList;
    }

    @Override
    public List<Transaction> getAll() {
        List<Transaction> transactionList = new ArrayList<>();
        ZoneOffset systemZoneOffset = ZoneId.systemDefault().getRules().getOffset(Instant.now());
        try (Connection conn = dataSource.getConnection()) {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM transactions");
            while (rs.next()) {
                transactionList.add(
                    new Transaction(
                    rs.getInt("id"),
                    rs.getInt("orgid"),
                    rs.getInt("destId"),
                    rs.getBigDecimal("amount"),
                    TransactionType.valueOf(rs.getString("type")),
                    rs.getTimestamp("timestamp").toLocalDateTime().atOffset(systemZoneOffset)
                ));
            }
        } catch (SQLException e) {}

        return transactionList;
    }

    @Override
    public boolean insert(Transaction transaction) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "INSERT INTO transactions (orgid, destid, amount, type) " +
                "VALUES (?, ?, ?, ?)"
            );
            st.setInt(1, transaction.orgID());
            st.setInt(2, transaction.destID());
            st.setBigDecimal(3, transaction.amount());
            st.setString(4, transaction.type().toString());
            st.executeUpdate();
            conn.commit();
        } catch (NullPointerException | SQLException e) {
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteByID(int id) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "DELETE FROM transactions WHERE id = ?"
            );
            st.setInt(1, id);
            st.executeUpdate();
            conn.commit();
        } catch (SQLException e) {
            return false;
        }
        return true;
    }

}
