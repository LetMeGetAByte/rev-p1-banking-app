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
import com.lmgbgpatr.dto.UserData;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.User;

public class UserDAO implements DataAccessObject<User> {

    private static final Logger logger = LoggerFactory.getLogger(UserDAO.class);

    private final DataSource dataSource;

    public UserDAO() {
        this.dataSource = DatabaseConfig.getDataSource();
    }

    public UserDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public User pack(Object o) {
        logger.info("Packing object: {}", o);
        try {
            ResultSet rs = (ResultSet) o;
            return new User(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("fname"),
                rs.getString("lname"),
                UserLevel.valueOf(rs.getString("level"))
            );
        } catch (SQLException e) {
            logger.warn("Failed to pack: {}", o, e);
        }
        return null;
    }

    @Override
    public User getByID(int id) {
        logger.info("Getting user by ID: {}", id);
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM users WHERE users.id = ?"
            );
            st.setInt(1, id);
            ResultSet rs = st.executeQuery();
            if (rs.next()) {
                return pack(rs);
            }
        } catch (SQLException e) {
            logger.warn("Failed to get user by ID: {}", id, e);
        }

        return null;
    }

    public User getByUsername(String username) {
        logger.info("Getting user by username: {}", username);
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM users WHERE users.username = ?"
            );
            st.setString(1, username);
            ResultSet rs = st.executeQuery();
            if (rs.next()) {
                return pack(rs);
            }
        } catch (SQLException e) {
            logger.warn("Failed to get user by username: {}", username, e);
        }

        return null;
    }

    @Override
    public List<User> getAll() {
        logger.info("Getting all users");
        List<User> userList = new ArrayList<>();

        try (Connection conn = dataSource.getConnection()) {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM users");
            while (rs.next()) {
                userList.add(pack(rs));
            }
        } catch (SQLException e) {
            logger.warn("Failed to get all users", e);
        }

        return userList;
    }

    @Override
    public boolean insert(User user) {
        logger.info("Inserting user: {}", user);
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "INSERT INTO users (username, password, fname, lname) " +
                "VALUES (?, ?, ?, ?)"
            );
            st.setString(1, user.username());
            st.setString(2, user.password());
            st.setString(3, user.fname());
            st.setString(4, user.lname());
            st.executeUpdate();
            conn.commit();
        } catch (NullPointerException | SQLException e) {
            logger.warn("Failed to insert user: {}", user, e);
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteByID(int id) {
        logger.info("Deleting user by ID: {}", id);
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "DELETE FROM users WHERE id = ?"
            );
            st.setInt(1, id);
            st.executeUpdate();
            conn.commit();
        } catch (SQLException e) {
            logger.warn("Failed to delete user by ID: {}", id, e);
            return false;
        }
        return true;
    }

    public boolean updateDataByID(int id, UserData data) {
        logger.info("Updating user by ID: {}", id);
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "UPDATE users SET " +
                "username = ?, " +
                "fname = ?, " +
                "lname = ? " +
                "WHERE id = ?"
            );
            st.setString(1, data.username());
            st.setString(2, data.fname());
            st.setString(3, data.lname());
            st.setInt(4, id);
            st.executeUpdate();
            conn.commit();
        } catch (SQLException e) {
            logger.warn("Failed to update user by ID: {}", id, e);
            return false;
        }
        return true;
    }
}
