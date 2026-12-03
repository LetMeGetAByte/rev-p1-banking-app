package com.lmgbgpatr.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.time.OffsetDateTime;

import com.lmgbgpatr.model.Log;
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


public class LogDAO implements DataAccessObject<Log> {

    private static final Dotenv dotenv = Dotenv.load();
    private static final String uri = dotenv.get("MONGOURL");
    private static final Logger logger = LoggerFactory.getLogger(LogDAO.class);

    @Override
    public Log pack(Object o) {
        logger.info("Packing object: {}", o);
        if (o == null) {
            return null;
        }
        Document logDocument = (Document) o;
        Object rawId = logDocument.get("_id");
        int id = rawId instanceof Number n ? n.intValue() : (rawId != null ? rawId.hashCode() : -1);
        Object empId = logDocument.get("employeeId");
        Object affId = logDocument.get("affectedId");
        Date tsDate = logDocument.getDate("timestamp");

        return new Log(
            id,
            empId instanceof Number n ? n.intValue() : -1,
            logDocument.getString("actionType"),
            affId instanceof Number n ? n.intValue() : -1,
            tsDate != null ? tsDate.toInstant().atOffset(ZoneOffset.UTC) : null,
            logDocument.getString("details")
        );
    }

    @Override
    public Log getByID(int id) {
        logger.info("Getting log by ID: {}", id);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("ActivityLogsBanking");

            Document logDocument = collection.find(eq("_id", id)).first();
            
            return pack(logDocument);
        } catch (MongoException e) {
            logger.warn("Failed to get log by ID: {}", id, e);
        }
        return null;
    }

    public Log getByEmployeeId(int employeeId) {
        logger.info("Getting log by employee ID: {}", employeeId);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("ActivityLogsBanking");

            Document logDocument = collection.find(eq("employeeId", employeeId)).first();
            
            return pack(logDocument);
        } catch (MongoException e) {
            logger.warn("Failed to get log by employee ID: {}", employeeId, e);
        }
        return null;
    }

    @Override
    public List<Log> getAll() {
        logger.info("Getting all logs");
        List<Log> logList = new ArrayList<>();
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("ActivityLogsBanking");

            for (Document doc : collection.find()) {
                logList.add(pack(doc));
            }
            return logList;
        } catch (MongoException e) {
            logger.warn("Failed to get all logs", e);
        }
        return null;
    }

    @Override
    public boolean insert(Log log) {
        logger.info("Inserting log: {}", log);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("ActivityLogsBanking");

            Document doc = new Document()
            .append("employeeId", log.employeeId())
            .append("actionType", log.actionType())
            .append("affectedId", log.affectedId())
            .append("timestamp", Date.from(log.timestamp().toInstant()))
            .append("details", log.details());

            collection.insertOne(doc);
        } catch (MongoException e) {
            logger.warn("Failed to insert log: {}", log, e);
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteByID(int id) {
        logger.info("Deleting log by ID: {}", id);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("ActivityLogsBanking");

            collection.deleteOne(eq("_id", id));
        } catch (MongoException e) {
            logger.warn("Failed to delete log by ID: {}", id, e);
            return false;
        }
        return true;
    }

}
