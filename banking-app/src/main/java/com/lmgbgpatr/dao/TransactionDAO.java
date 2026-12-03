package com.lmgbgpatr.dao;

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

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lmgbgpatr.dao.config.DatabaseConfig;
import com.lmgbgpatr.dto.TransactionType;
import com.lmgbgpatr.model.Transaction;


public class TransactionDAO implements DataAccessObject<Transaction> {

    private static final Logger logger = LoggerFactory.getLogger(TransactionDAO.class);
    
    private final DataSource dataSource;

    public TransactionDAO() {
        this.dataSource = DatabaseConfig.getDataSource();
    }

    public TransactionDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Transaction pack(Object o) {
        logger.info("Packing object: {}", o);
        try {
            ZoneOffset systemZoneOffset = ZoneId.systemDefault().getRules().getOffset(Instant.now());
            ResultSet rs = (ResultSet) o;
            return new Transaction(
                rs.getInt("id"),
                rs.getLong("orgno"),
                rs.getLong("destno"),
                rs.getBigDecimal("amount"),
                rs.getBigDecimal("obal"),
                rs.getBigDecimal("dbal"),
                TransactionType.valueOf(rs.getString("type")),
                rs.getObject("empid", Integer.class),
                rs.getTimestamp("timestamp").toLocalDateTime().atOffset(systemZoneOffset)
            );
        } catch (SQLException e) {
            logger.warn("Failed to pack: {}", o, e);
        }
        return null;
    }

    @Override
    public Transaction getByID(int id) {
        logger.info("Getting transaction by ID: {}", id);
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM transactions WHERE transactions.id = ?"
            );
            st.setInt(1, id);
            ResultSet rs = st.executeQuery();
            if (rs.next()) {
                return pack(rs);
            }
        } catch (SQLException e) {
            logger.warn("Failed to get transaction by ID: {}", id, e);
        }

        return null;
    }

    /**
     * Retrieves all txs where no. matches either the orgid OR the destid.
     * @param no - Account No.
     * @return List of matching txs
     */
    public List<Transaction> getByAccountNO(long no) {
        logger.info("Getting transactions by account no.: {}", no);
        List<Transaction> transactionList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM transactions " +
                "WHERE orgno = ? OR destno = ?"
            );
            st.setLong(1, no);
            st.setLong(2, no);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                transactionList.add(pack(rs));
            }
        } catch (SQLException e) {
            logger.warn("Failed to get transactions by account no.: {}", no, e);
        }

        return transactionList;
    }

    public List<Transaction> getByAccountNOs(Long... nos) {
        logger.info("Getting transactions by account no.s: {}", (Object) nos);
        List<Transaction> transactionList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection()) {
            for (long no : nos) {
                PreparedStatement st = conn.prepareStatement(
                    "SELECT * FROM transactions " +
                    "WHERE orgno = ? OR destno = ?"
                );
                st.setLong(1, no);
                st.setLong(2, no);
                ResultSet rs = st.executeQuery();
                while (rs.next()) {
                    transactionList.add(pack(rs));
                }
            }
        } catch (SQLException e) {
            logger.warn("Failed to get transactions by account no.s: {}", (Object) nos, e);
        }

        return transactionList;
    }
    
    public List<Transaction> getByOrgNO(long orgno) {
        logger.info("Getting transactions by originating account no.: {}", orgno);
        List<Transaction> transactionList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM transactions WHERE transactions.orgno = ?"
            );
            st.setLong(1, orgno);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                transactionList.add(pack(rs));
            }
        } catch (SQLException e) {
            logger.warn("Failed to get transactions by originating account no.: {}", orgno, e);
        }

        return transactionList;
    }

    public List<Transaction> getByDestNO(long destno) {
        logger.info("Getting transactions by destination account no.: {}", destno);
        List<Transaction> transactionList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM transactions WHERE transactions.destno = ?"
            );
            st.setLong(1, destno);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                transactionList.add(pack(rs));
            }
        } catch (SQLException e) {
            logger.warn("Failed to get transactions by destination account no.: {}", destno, e);
        }

        return transactionList;
    }

    @Override
    public List<Transaction> getAll() {
        logger.info("Getting all transactions");
        List<Transaction> transactionList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection()) {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM transactions");
            while (rs.next()) {
                transactionList.add(pack(rs));
            }
        } catch (SQLException e) {
            logger.warn("Failed to get all transactions", e);
        }

        return transactionList;
    }

    @Override
    public boolean insert(Transaction transaction) {
        logger.info("Inserting transaction: {}", transaction);
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "INSERT INTO transactions (orgno, destno, amount, obal, dbal, type, empid) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)"
            );
            st.setLong(1, transaction.orgNO());
            st.setLong(2, transaction.destNO());
            st.setBigDecimal(3, transaction.amount());
            st.setBigDecimal(4, transaction.oBal());
            st.setBigDecimal(5, transaction.dBal());
            st.setString(6, transaction.type().toString());
            if (transaction.empID() != null) {
                st.setInt(7, transaction.empID());
            } else {
                st.setNull(7, java.sql.Types.INTEGER);
            }
            st.executeUpdate();
            conn.commit();
        } catch (NullPointerException | SQLException e) {
            logger.warn("Failed to insert transaction: {}", transaction, e);
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteByID(int id) {
        logger.info("Deleting transaction by ID: {}", id);
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "DELETE FROM transactions WHERE id = ?"
            );
            st.setInt(1, id);
            st.executeUpdate();
            conn.commit();
        } catch (SQLException e) {
            logger.warn("Failed to delete transaction by ID: {}", id, e);
            return false;
        }
        return true;
    }

}
