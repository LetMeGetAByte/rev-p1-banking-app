package com.lmgbgpatr.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.time.OffsetDateTime;

import com.lmgbgpatr.model.Log;
import com.lmgbgpatr.model.Note;

import static com.mongodb.client.model.Filters.eq;

import org.bson.Document;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;

import io.github.cdimascio.dotenv.Dotenv;


public class LogDAO implements DataAccessObject<Log> {
    private static final Dotenv dotenv = Dotenv.configure()
    .directory(System.getProperty("dotenv.dir", "."))
    .ignoreIfMissing()
    .load();

    String uri = dotenv.get("MONGOURL");

    @Override
    public Log getByID(int id) {
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("ActivityLogsBanking");

            Document logDocument = collection.find(eq("_id", id)).first();
            
            return new Log(
                logDocument.getInteger("_id"),
                logDocument.getInteger("employeeId"),
                logDocument.getString("actionType"),
                logDocument.getInteger("affectedId"),
                logDocument.getDate("timestamp").toInstant().atOffset( ZoneOffset.UTC ),
                logDocument.getString("details")
            );
        } catch (MongoException e) {}

        return null;
    }

    public Log getByEmployeeId(int employeeId) {
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("ActivityLogsBanking");

            Document logDocument = collection.find(eq("employeeId", employeeId)).first();
            
            return new Log(
                logDocument.getInteger("_id"),
                logDocument.getInteger("employeeId"),
                logDocument.getString("actionType"),
                logDocument.getInteger("affectedId"),
                logDocument.getDate("timestamp").toInstant().atOffset( ZoneOffset.UTC ),
                logDocument.getString("details")
            );
        } catch (MongoException e) {}

        return null;
    }

    @Override
    public List<Log> getAll() {
        List<Log> logList = new ArrayList<>();
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("ActivityLogsBanking");

            for (Document doc : collection.find()) {
                Log myLog = new Log(
                    doc.getInteger("_id"),
                    doc.getInteger("employeeId"),
                    doc.getString("actionType"),
                    doc.getInteger("affectedId"),
                    doc.getDate("timestamp").toInstant().atOffset( ZoneOffset.UTC ),
                    doc.getString("details")
            );
                logList.add(myLog);
            }
            return logList;
            
        } catch (MongoException e) {}

        return null;
    }

    @Override
    public void insert(Log log) {
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("ActivityLogsBanking");

            Document doc = new Document()
            .append("employeeId", log.employeeId())
            .append("actionType", log.actionType())
            .append("affectedId", log.affectedId())
            .append("timestamp", OffsetDateTime.from(log.timestamp().toInstant()))
            .append("details", log.details());

            collection.insertOne(doc);
        } catch (MongoException e) {
            throw new RuntimeException("Failed to insert note " + log.id(), e);
        }

    }

    @Override
    public void deleteByID(int id) {
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("ActivityLogsBanking");

            collection.deleteOne(eq("_id", id));
            
            
        } catch (MongoException e) {}

    }

}
