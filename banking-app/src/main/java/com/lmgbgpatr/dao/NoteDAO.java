package com.lmgbgpatr.dao;

import java.util.ArrayList;
import java.util.List;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Date;

import com.lmgbgpatr.model.Note;

import static com.mongodb.client.model.Filters.eq;

import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;

import io.github.cdimascio.dotenv.Dotenv;

public class NoteDAO implements DataAccessObject<Note> {
    
    private static final Logger logger = LoggerFactory.getLogger(NoteDAO.class);
    private static final Dotenv dotenv = Dotenv.load();

    String uri = dotenv.get("MONGOURL");

    private static int readInt(Document doc, String primaryKey, String fallbackKey, int defaultVal) {
        Object val = doc.get(primaryKey);
        if (val == null && fallbackKey != null) {
            val = doc.get(fallbackKey);
        }
        return val instanceof Number n ? n.intValue() : defaultVal;
    }

    private static String[] readTags(Document doc) {
        Object raw = doc.get("tags");
        if (raw instanceof List<?> list) {
            return list.stream()
                .filter(e -> e != null)
                .map(Object::toString)
                .toArray(String[]::new);
        }
        if (raw instanceof String[] arr) {
            return arr;
        }
        return new String[0];
    }

    @Override
    public Note pack(Object o) {
        logger.info("Packing object: {}", o);
        if (o == null) {
            return null;
        }
        Document noteDocument = (Document) o;
        Object rawId = noteDocument.get("_id");
        int id = rawId instanceof Number n ? n.intValue() : (rawId != null ? rawId.hashCode() : -1);
        Date tsDate = noteDocument.getDate("timestamp");
        OffsetDateTime ts = tsDate != null ? tsDate.toInstant().atOffset(ZoneOffset.UTC) : null;

        return new Note(
            id,
            readInt(noteDocument, "accountId", "accountID", -1),
            readInt(noteDocument, "employeeId", "employeeID", -1),
            noteDocument.getString("text"),
            readTags(noteDocument),
            ts,
            readInt(noteDocument, "transactionID", "transactionId", -1)
        );
    }

    @Override
    public Note getByID(int id) {
        logger.info("Getting note by ID: {}", id);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            Document noteDocument = collection.find(eq("_id", id)).first();
            
            return pack(noteDocument);
        } catch (MongoException e) {
            logger.warn("Failed to get note by ID: {}", id, e);
        }

        return null;
    }

    public Note getByAccountId(int accountId) {
        logger.info("Getting note by account ID: {}", accountId);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            Document noteDocument = collection.find(eq("accountId", accountId)).first();
            
            return pack(noteDocument);
        } catch (MongoException e) {
            logger.warn("Failed to get note by account ID: {}", accountId, e);
        }

        return null;
    }

    public Note getByEmployeeId(int employeeId) {
        logger.info("Getting note by employee ID: {}", employeeId);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            Document noteDocument = collection.find(eq("employeeId", employeeId)).first();
            
            return pack(noteDocument);
        } catch (MongoException e) {
            logger.warn("Failed to get note by employee ID: {}", employeeId, e);
        }

        return null;
    }

    @Override
    public List<Note> getAll() {
        logger.info("Getting all notes");
        List<Note> noteList = new ArrayList<>();
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            for (Document doc : collection.find()) {
                Note packed = pack(doc);
                if (packed != null) {
                    noteList.add(packed);
                }
            }
            return noteList;
            
        } catch (MongoException e) {
            logger.warn("Failed to get all notes", e);
        }

        return null;
    }

    @Override
    public boolean insert(Note note) {
        logger.info("Inserting note: {}", note);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            List<String> tagList = note.tags() != null ? java.util.Arrays.asList(note.tags()) : List.of();

            Document doc = new Document()
            .append("accountId", note.accountID())
            .append("employeeId", note.employeeID())
            .append("text", note.text())
            .append("tags", tagList)
            .append("timestamp", Date.from(note.timestamp().toInstant()))
            .append("transactionID", note.transactionID());

            collection.insertOne(doc);
        } catch (MongoException e) {
            logger.warn("Failed to insert note: {}", note, e);
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteByID(int id) {
        logger.info("Deleting note by ID: {}", id);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            collection.deleteOne(eq("_id", id));
        } catch (MongoException e) {
            logger.warn("Failed to delete note by ID: {}", id, e);
            return false;
        }
        return true;
    }
    
}
