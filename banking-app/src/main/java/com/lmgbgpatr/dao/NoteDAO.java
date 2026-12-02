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

    @Override
    public Note pack(Object o) {
        logger.info("Packing object: {}", o);
        Document noteDocument = (Document) o;
        return new Note(
            noteDocument.getInteger("_id"),
            noteDocument.getInteger("accountID"),
            noteDocument.getInteger("employeeID"),
            noteDocument.getString("text"),
            noteDocument.get("tags", String[].class),
            noteDocument.getDate("timestamp").toInstant().atOffset( ZoneOffset.UTC ),
            noteDocument.getInteger("transactionID")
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
                noteList.add(pack(doc));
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

            Document doc = new Document()
            .append("accountId", note.accountID())
            .append("employeeId", note.employeeID())
            .append("text", note.text())
            .append("tags", note.tags())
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
