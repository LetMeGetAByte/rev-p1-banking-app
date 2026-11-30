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
import java.util.Arrays;

import javax.sql.DataSource;

import com.lmgbgpatr.dao.config.DatabaseConfig;
import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.User;
import com.lmgbgpatr.model.Transaction;
import com.lmgbgpatr.model.Note;

import static com.mongodb.client.model.Filters.eq;

import org.bson.Document;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;

import io.github.cdimascio.dotenv.Dotenv;

public class NoteDAO implements DataAccessObject<Note> {
    private static final Dotenv dotenv = Dotenv.load();

    String uri = dotenv.get("MONGOURL");

    @Override
    public Note getByID(int id) {
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            Document noteDocument = collection.find(eq("_id", id)).first();
            
            return new Note(
                noteDocument.getInteger("_id"),
                noteDocument.getInteger("accountId"),
                noteDocument.getInteger("employeeId"),
                noteDocument.getString("text"),
                noteDocument.get("tags", String[].class)
            );
        } catch (MongoException e) {}

        return null;
    }

    public Note getByAccountId(int accountId) {
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            Document noteDocument = collection.find(eq("accountId", accountId)).first();
            
            return new Note(
                noteDocument.getInteger("_id"),
                noteDocument.getInteger("accountId"),
                noteDocument.getInteger("employeeId"),
                noteDocument.getString("text"),
                noteDocument.get("tags", String[].class)
            );
        } catch (MongoException e) {}

        return null;
    }

    public Note getByEmployeeId(int employeeId) {
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            Document noteDocument = collection.find(eq("employeeId", employeeId)).first();
            
            return new Note(
                noteDocument.getInteger("_id"),
                noteDocument.getInteger("accountId"),
                noteDocument.getInteger("employeeId"),
                noteDocument.getString("text"),
                noteDocument.get("tags", String[].class)
            );
        } catch (MongoException e) {}

        return null;
    }

    @Override
    public List<Note> getAll() {
        List<Note> noteList = new ArrayList<>();
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            for (Document doc : collection.find()) {
                Note myNote = new Note(
                    doc.getInteger("_id"),
                    doc.getInteger("accountId"),
                    doc.getInteger("employeeId"),
                    doc.getString("text"),
                    doc.get("tags", String[].class)
                );
                noteList.add(myNote);
            }
            return noteList;
            
        } catch (MongoException e) {}

        return null;
    }

    @Override
    public void insert(Note note) {
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            Document doc = new Document()
            .append("accountId", note.accountID())
            .append("employeeId", note.employeeID())
            .append("text", note.text())
            .append("tags", note.tags());

            collection.insertOne(doc);
        } catch (MongoException e) {
            throw new RuntimeException("Failed to insert note " + note.id(), e);
        }

    }

    @Override
    public void deleteByID(int id) {
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("AccountNotesBanking");

            collection.deleteOne(eq("_id", id));
            
            
        } catch (MongoException e) {}

    }
    
}
