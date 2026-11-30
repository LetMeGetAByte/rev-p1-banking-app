package dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lmgbgpatr.dao.LogDAO;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Log;

import static com.mongodb.client.model.Filters.eq;

import org.bson.Document;
import org.bson.conversions.Bson;

import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;

import io.github.cdimascio.dotenv.Dotenv;

@ExtendWith(MockitoExtension.class)
public class LogDAOTest {
    
    private MockedStatic<MongoClients> mockedClients;

    @Mock MongoClients mockClients;
    @Mock MongoClient mockClient;
    @Mock MongoDatabase mockDB;
    @Mock MongoCollection<Document> mockCollection;
    @Mock FindIterable<Document> mockFind;
    @Mock MongoCursor<Document> mockCursor;

    @InjectMocks
    LogDAO logDao;

    static final OffsetDateTime TS =
        OffsetDateTime.of(2024, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC);

    Log log0 = new Log(0, 0, "mocked action", 1, TS, "mock details");
    Log log1 = new Log(2, 3, "mocked action 2", 4, TS.plusDays(1), "mock details 2");

    private Document toDoc(Log l) {
        return new Document("_id", l.id())
            .append("employeeId", l.employeeId())
            .append("actionType", l.actionType())
            .append("affectedId", l.affectedId())
            .append("timestamp", Date.from(l.timestamp().toInstant()))
            .append("details", l.details());
    }

    @BeforeEach
    void setUp() {
        mockedClients = mockStatic(MongoClients.class);
        mockedClients.when(() -> MongoClients.create(nullable(String.class)))
                    .thenReturn(mockClient);
        when(mockClient.getDatabase(anyString())).thenReturn(mockDB);
        when(mockDB.getCollection(anyString())).thenReturn(mockCollection);
    }

    @AfterEach
    void tearDown() {
        mockedClients.close();
    }

    @Test
    void getByID_found_returnsLog() {
        when(mockCollection.find(any(Bson.class))).thenReturn(mockFind);
        when(mockFind.first()).thenReturn(toDoc(log1));

        assertEquals(log1, logDao.getByID(2));
    }

    @Test
    void getAll_returnsAllLogs() {
        when(mockCollection.find()).thenReturn(mockFind);
        when(mockFind.iterator()).thenReturn(mockCursor);
        when(mockCursor.hasNext()).thenReturn(true, true, false);
        when(mockCursor.next()).thenReturn(toDoc(log0), toDoc(log1));

        assertEquals(List.of(log0, log1), logDao.getAll());
    }

    @Test
    void insert_callsInsertOne() {
        logDao.insert(log0);

        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
        verify(mockCollection).insertOne(captor.capture());
        assertEquals("mocked action", captor.getValue().getString("actionType"));
        assertEquals(0, captor.getValue().getInteger("employeeId"));
    }

    @Test
    void deleteByID_callsDeleteOne() {
        logDao.deleteByID(5);

        verify(mockCollection).deleteOne(any(Bson.class));
    }
}
