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
import java.sql.Timestamp;

import javax.sql.DataSource;

import com.lmgbgpatr.dao.config.DatabaseConfig;
import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.User;
import com.lmgbgpatr.model.Log;
import com.lmgbgpatr.model.Transaction;


public class LogDAO implements DataAccessObject<Log> {
    private final DataSource dataSource;

    public LogDAO() {
        this.dataSource = DatabaseConfig.getDataSource();
    }

    public LogDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }
    
    @Override
    public Log getByID(int id) {
        ZoneOffset systemZoneOffset = ZoneId.systemDefault().getRules().getOffset(Instant.now());
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement st = conn.prepareStatement(
                "SELECT * FROM logss WHERE transactions.id = ?"
            );
            st.setInt(1, id);
            ResultSet rs = st.executeQuery();
            if (rs.next()) {
                return new Log(
                    rs.getInt("id"),
                    rs.getString("sub"),
                    rs.getString("desc"),
                    (String[]) rs.getObject("tags"),
                    rs.getTimestamp("timestamp").toLocalDateTime().atOffset(systemZoneOffset)
                );
            }
        } catch (SQLException e) {}

        return null;
    }

    @Override
    public List<Log> getAll() {
        List<Log> logList = new ArrayList<>();
        ZoneOffset systemZoneOffset = ZoneId.systemDefault().getRules().getOffset(Instant.now());
        try (Connection conn = dataSource.getConnection()) {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM logs");
            while (rs.next()) {
                logList.add(
                    new Log(
                    rs.getInt("id"),
                    rs.getString("sub"),
                    rs.getString("desc"),
                    (String[]) rs.getObject("tags"),
                    rs.getTimestamp("timestamp").toLocalDateTime().atOffset(systemZoneOffset)
                )
                );
            }
        } catch (SQLException e) {}

        return logList;
    }

    @Override
    public void insert(Log log) {

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "INSERT INTO logs (id, sub, desc) " +
                "VALUES (?, ?, ?, ?)"
            );
            st.setInt(1, log.id());
            st.setString(2, log.sub());
            st.setString(3, log.desc());
            st.setObject(4, log.tags());
            st.setTimestamp(5, Timestamp.valueOf(log.timestamp().atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime()));
            st.executeUpdate();
            conn.commit();
        } catch (NullPointerException | SQLException e) {}
    }

    @Override
    public void deleteByID(int id) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement st = conn.prepareStatement(
                "DELETE FROM logs WHERE id = ?"
            );
            st.setInt(1, id);
            st.executeUpdate();
            conn.commit();
        } catch (SQLException e) {}
    }

}
