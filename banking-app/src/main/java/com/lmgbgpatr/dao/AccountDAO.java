package com.lmgbgpatr.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lmgbgpatr.dao.config.DatabaseConfig;
import com.lmgbgpatr.dto.AccountStanding;
import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.User;

public class AccountDAO implements DataAccessObject<Account> {

    private static final Logger logger = LoggerFactory.getLogger(AccountDAO.class);

    private final DataSource dataSource;

    public AccountDAO() {
        this.dataSource = DatabaseConfig.getDataSource();
    }

    public AccountDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Account pack(Object o) {
        logger.info("Packing object: {}", o);
        try {
            ResultSet rs = (ResultSet) o;
            return new Account(
                rs.getInt("id"),
                rs.getInt("custid"),
                rs.getLong("accno"),
                AccountType.valueOf(rs.getString("type")),
                AccountStanding.valueOf(rs.getString("standing")),
                rs.getBigDecimal("balance")
            );
        } catch (SQLException e) {
            logger.warn("Failed to pack: {}", o, e);
        }

        return null;
    }

    @Override
    public Account getByID(int id) {
        logger.info("Getting account by ID: {}", id);
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM accounts WHERE accounts.id = ?"
            );
            st.setInt(1, id);
            ResultSet rs = st.executeQuery();
            if (rs.next()) {
                return pack(rs);
            }
        } catch (SQLException e) {
            logger.warn("Failed to get account by ID: {}", id, e);
        }

        return null;
    }

    public Account getByNO(long no) {
        logger.info("Getting account by no.: {}", no);
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM accounts WHERE accounts.id = ?"
            );
            st.setLong(1, no);
            ResultSet rs = st.executeQuery();
            if (rs.next()) {
                return pack(rs);
            }
        } catch (SQLException e) {
            logger.warn("Failed to get account by ID: {}", no, e);
        }

        return null;
    }

    public List<Account> getByCustID(int id) {
        logger.info("Getting account by custID: {}", id);
        List<Account> accountList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM accounts WHERE accounts.custid = ?"
            );
            st.setInt(1, id);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                accountList.add(pack(rs));
            }
        } catch (SQLException e) {
            logger.warn("Failed to get accounts by custID: {}", id, e);
        }

        return accountList;
    }

    @Override
    public List<Account> getAll() {
        logger.info("Getting all accounts");
        List<Account> accountList = new ArrayList<>();

        try (Connection conn = dataSource.getConnection()) {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM accounts");
            while (rs.next()) {
                accountList.add(pack(rs));
            }
        } catch (SQLException e) {
            logger.warn("Failed to get all accounts", e);
        }

        return accountList;
    }

    @Override
    public boolean insert(Account account) {
        logger.info("Inserting account: {}", account);
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "INSERT INTO accounts (custid, type) " +
                "VALUES (?, ?)"
            );
            st.setInt(1, account.custID());
            st.setString(2, account.type().toString());
            st.executeUpdate();
            conn.commit();
        } catch (NullPointerException | SQLException e) {
            logger.warn("Failed to insert account: {}", account, e);
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteByID(int id) {
        logger.info("Deleting account by ID: {}", id);
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "DELETE FROM users WHERE id = ?"
            );
            st.setInt(1, id);
            st.executeUpdate();
            conn.commit();
        } catch (SQLException e) {
            logger.warn("Failed to delete account by ID: {}", id, e);
            return false;
        }
        return true;
    }

    public boolean updateAccount(Account account) {
        logger.info("Updating account: {}", account);
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "UPDATE accounts SET " +
                "id = ?, " +
                "custid = ?, " +
                "type = ?, " +
                "standing = ?, " +
                "balance = ? " +
                "WHERE id = ?"
            );
            st.setInt(1, account.id());
            st.setInt(2, account.custID());
            st.setString(3, account.type().toString());
            st.setString(4, account.standing().toString());
            st.setBigDecimal(5, account.balance());
            st.setInt(6, account.id());
            st.executeUpdate();
            conn.commit();
        } catch (SQLException e) {
            logger.warn("Failed to update account: {}", account, e);
            return false;
        }
        return true;
    }

    public boolean updateAccounts(Account... accounts) {
        logger.info("Updating accounts: {}", (Object[]) accounts);
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            for (Account account : accounts) {
                PreparedStatement st = conn.prepareStatement(
                    "UPDATE accounts SET " +
                    "id = ?, " +
                    "custid = ?, " +
                    "type = ?, " +
                    "standing = ?, " +
                    "balance = ? " +
                    "WHERE id = ?"
                );
                st.setInt(1, account.id());
                st.setInt(2, account.custID());
                st.setString(3, account.type().toString());
                st.setString(4, account.standing().toString());
                st.setBigDecimal(5, account.balance());
                st.setInt(6, account.id());
                st.executeUpdate();
            }
            conn.commit();
        } catch (SQLException e) {
            logger.warn("Failed to update accounts: {}", (Object[]) accounts, e);
            return false;
        }
        return true;
    }
}
