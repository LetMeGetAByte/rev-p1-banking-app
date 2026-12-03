package dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dto.TransactionType;
import com.lmgbgpatr.model.Transaction;

@ExtendWith(MockitoExtension.class)
public class TransactionDAOTest {

    @Mock
    private DataSource mockDS;
    @Mock
    private Connection mockConn;
    @Mock
    private Statement mockStmt;
    @Mock
    private PreparedStatement mockPstmt;
    @Mock
    private ResultSet mockRS;

    @InjectMocks
    private TransactionDAO dao;

    private final ZoneOffset systemZoneOffset =
        ZoneId.systemDefault().getRules().getOffset(Instant.now());

    Transaction mockTx0 =
    new Transaction(
        0,
        10,
        20,
        new BigDecimal(100.50),
        new BigDecimal(100.50),
        new BigDecimal(100.50),
        TransactionType.TRANSFER,
        null,
        OffsetDateTime.of(2026, 1, 15, 10, 30, 0, 0, systemZoneOffset)
    );
    
    Transaction mockTx1 =
        new Transaction(
            1,
            11,
            21,
            new BigDecimal(250.75),
            new BigDecimal(250.75),
            new BigDecimal(250.75),
            TransactionType.WITHDRAWAL,
            2,
            OffsetDateTime.of(2026, 2, 20, 14, 45, 0, 0, systemZoneOffset)
        );

    Transaction[] mockTxArr = new Transaction[]{mockTx0, mockTx1};

    @Nested
    class TestPreparedStatementNonUpdateMethods {

        @BeforeEach
        void setUpDefaultMockBehavior() throws SQLException {
            when(mockDS.getConnection()).thenReturn(mockConn);
            when(mockConn.prepareStatement(anyString())).thenReturn(mockPstmt);
            when(mockPstmt.executeQuery()).thenReturn(mockRS);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 1})
        void validID_getID_returnTransaction(int id) throws SQLException {
            Transaction expected = mockTxArr[id];
            when(mockRS.next()).thenReturn(true);
            when(mockRS.getInt("id")).thenReturn(expected.id());
            when(mockRS.getLong("orgno")).thenReturn(expected.orgNO());
            when(mockRS.getLong("destno")).thenReturn(expected.destNO());
            when(mockRS.getBigDecimal("amount")).thenReturn(expected.amount());
            when(mockRS.getBigDecimal("obal")).thenReturn(expected.oBal());
            when(mockRS.getBigDecimal("dbal")).thenReturn(expected.dBal());
            when(mockRS.getString("type")).thenReturn(expected.type().toString());
            when(mockRS.getObject("empid", Integer.class)).thenReturn(expected.empID());
            when(mockRS.getTimestamp("timestamp"))
                .thenReturn(Timestamp.valueOf(expected.timestamp().toLocalDateTime()));

            Transaction actual = dao.getByID(id);

            assertEquals(expected, actual);
            verify(mockPstmt).setInt(1, expected.id());
        }

        @Test
        void invalidID_getID_returnNull() throws SQLException {
            when(mockRS.next()).thenReturn(false);

            int id = -1; // no transaction has a negative id
            Transaction actual = dao.getByID(id);

            assertNull(actual);
            verify(mockPstmt).setInt(1, id);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 1})
        void validOrgID_getOrgID_returnTransaction(int index) throws SQLException {
            Transaction expected = mockTxArr[index];
            when(mockRS.next()).thenReturn(true, false);
            when(mockRS.getInt("id")).thenReturn(expected.id());
            when(mockRS.getLong("orgno")).thenReturn(expected.orgNO());
            when(mockRS.getLong("destno")).thenReturn(expected.destNO());
            when(mockRS.getBigDecimal("amount")).thenReturn(expected.amount());
            when(mockRS.getBigDecimal("obal")).thenReturn(expected.oBal());
            when(mockRS.getBigDecimal("dbal")).thenReturn(expected.dBal());
            when(mockRS.getString("type")).thenReturn(expected.type().toString());
            when(mockRS.getObject("empid", Integer.class)).thenReturn(expected.empID());
            when(mockRS.getTimestamp("timestamp"))
                .thenReturn(Timestamp.valueOf(expected.timestamp().toLocalDateTime()));

            List<Transaction> actual = dao.getByOrgNO(expected.orgNO());

            assertEquals(List.of(expected), actual);
            verify(mockPstmt).setLong(1, expected.orgNO());
        }

        @Test
        void invalidOrgID_getOrgID_returnEmptyList() throws SQLException {
            when(mockRS.next()).thenReturn(false);

            long orgNO = -1L;
            List<Transaction> actual = dao.getByOrgNO(orgNO);

            assertTrue(actual.isEmpty());
            verify(mockPstmt).setLong(1, orgNO);
        }
    }

    @Nested
    class TestStatementMethods {

        @BeforeEach
        void setUpDefaultMockBehavior() throws SQLException {
            when(mockDS.getConnection()).thenReturn(mockConn);
            when(mockConn.createStatement()).thenReturn(mockStmt);
            when(mockStmt.executeQuery(anyString())).thenReturn(mockRS);
        }

        @Test
        void populatedTxTable_getAll_returnHydratedList() throws SQLException {
            when(mockRS.next()).thenReturn(true, true, false);
            when(mockRS.getInt("id")).thenReturn(mockTx0.id(), mockTx1.id());
            when(mockRS.getLong("orgno")).thenReturn(mockTx0.orgNO(), mockTx1.orgNO());
            when(mockRS.getLong("destno")).thenReturn(mockTx0.destNO(), mockTx1.destNO());
            when(mockRS.getBigDecimal("amount")).thenReturn(mockTx0.amount(), mockTx1.amount());
            when(mockRS.getBigDecimal("obal")).thenReturn(mockTx0.oBal(), mockTx1.oBal());
            when(mockRS.getBigDecimal("dbal")).thenReturn(mockTx0.dBal(), mockTx1.dBal());
            when(mockRS.getString("type"))
                .thenReturn(mockTx0.type().toString(), mockTx1.type().toString());
            when(mockRS.getObject("empid", Integer.class)).thenReturn(mockTx0.empID(), mockTx1.empID());
            when(mockRS.getTimestamp("timestamp")).thenReturn(
                Timestamp.valueOf(mockTx0.timestamp().toLocalDateTime()),
                Timestamp.valueOf(mockTx1.timestamp().toLocalDateTime())
            );

            List<Transaction> actual = dao.getAll();

            assertEquals(List.of(mockTx0, mockTx1), actual);
            // each transaction has one int field (id); orgno and destno are longs
            verify(mockRS, times(mockTxArr.length)).getInt(anyString());
        }

        @Test
        void unpopulatedTxTable_getAll_returnEmptyList() throws SQLException {
            when(mockRS.next()).thenReturn(false);

            List<Transaction> actual = dao.getAll();

            assertTrue(actual.isEmpty());
            verify(mockRS, times(0)).getInt(anyString());
        }
    }

    @Nested
    class TestUpdateMethods {

        @BeforeEach
        void setUpDefaultMockBehavior() throws SQLException {
            when(mockDS.getConnection()).thenReturn(mockConn);
            when(mockConn.prepareStatement(anyString())).thenReturn(mockPstmt);
        }

        @Test
        void validTransaction_insert_unpackModelAndCommit() throws SQLException {
            dao.insert(mockTx0);

            verify(mockPstmt).setLong(1, mockTx0.orgNO());
            verify(mockPstmt).setLong(2, mockTx0.destNO());
            verify(mockPstmt).setBigDecimal(3, mockTx0.amount());
            verify(mockPstmt).setBigDecimal(4, mockTx0.oBal());
            verify(mockPstmt).setBigDecimal(5, mockTx0.dBal());
            verify(mockPstmt).setString(6, mockTx0.type().toString());
            verify(mockPstmt).setNull(7, java.sql.Types.INTEGER);
            verify(mockPstmt, times(1)).executeUpdate();
            verify(mockConn, times(1)).setAutoCommit(false);
            verify(mockConn, times(1)).commit();
        }

        @Test
        void employeeInitiatedTransaction_insert_bindsEmpIdAndCommits() throws SQLException {
            dao.insert(mockTx1);

            verify(mockPstmt).setInt(7, mockTx1.empID());
            verify(mockPstmt, times(1)).executeUpdate();
            verify(mockConn, times(1)).commit();
        }

        @Test
        void invalidTransaction_insert_noCommit() throws SQLException {
            dao.insert(null);

            verify(mockConn, times(1)).setAutoCommit(false);
            verify(mockPstmt, times(0)).executeUpdate();
            verify(mockConn, times(0)).commit();
        }

        @Test
        void validID_deleteByID_executeAndCommit() throws SQLException {
            dao.deleteByID(mockTx0.id());

            verify(mockPstmt).setInt(1, mockTx0.id());
            verify(mockPstmt, times(1)).executeUpdate();
            verify(mockConn, times(1)).setAutoCommit(false);
            verify(mockConn, times(1)).commit();
        }

        @Test
        void sqlException_deleteByID_noCommit() throws SQLException {
            when(mockPstmt.executeUpdate()).thenThrow(new SQLException());

            dao.deleteByID(-1);

            verify(mockConn, times(1)).setAutoCommit(false);
            verify(mockConn, times(0)).commit();
        }
    }
}