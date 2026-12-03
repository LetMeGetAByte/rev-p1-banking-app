package com.lmgbgpatr.dao;

import com.lmgbgpatr.model.Note;
import com.lmgbgpatr.model.Tag;

import static com.mongodb.client.model.Filters.eq;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mongodb.MongoException;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;

import io.github.cdimascio.dotenv.Dotenv;

public class TagDAO implements DataAccessObject<Tag> {
    private static final Logger logger = LoggerFactory.getLogger(TagDAO.class);
    private static final Dotenv dotenv = Dotenv.load();

    String uri = dotenv.get("MONGOURL");

    public Tag pack(Object o) {
        logger.info("Packing object: {}", o);
        if (o == null) {
            return null;
        }
        Document tagDocument = (Document) o;
        Object rawId = tagDocument.get("_id");
        int id = rawId instanceof Number n ? n.intValue() : (rawId != null ? rawId.hashCode() : -1);
        return new Tag(
            id,
            tagDocument.getString("tag")
        );
    }

    @Override
    public Tag getByID(int id) {
        logger.info("Getting tag by ID: {}", id);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("TagCollection");

            Document tagDocument = collection.find(eq("_id", id)).first();

            return pack(tagDocument);
        } catch (MongoException e) {
            logger.warn("Failed to get note by ID: {}", id, e);
        }

        return null;
    }

    @Override
    public List<Tag> getAll() {
        logger.info("Getting all notes");
        List<Tag> tagList = new ArrayList<>();
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("TagCollection");

            for (Document doc : collection.find()) {
                Tag packed = pack(doc);
                if (packed != null) {
                    tagList.add(packed);
                }
            }
            return tagList;
            
        } catch (MongoException e) {
            logger.warn("Failed to get all tags", e);
        }

        return null;
    }

    @Override
    public boolean insert(Tag tag) {
        logger.info("Inserting note: {}", tag);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("TagCollection");

            Document doc = new Document()
            .append("tag", tag.tag());
            
            collection.createIndex(Indexes.ascending("tag"), new IndexOptions().unique(true));
            
            try {
                collection.insertOne(doc);
            } catch (MongoException e) {
                //hi
            }
            
        } catch (MongoException e) {
            logger.warn("Failed to insert tag: {}", tag, e);
            return false;
        }
        return true;
    }
    
    @Override
    public boolean deleteByID(int id) {
        logger.info("Deleting log by ID: {}", id);
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("TagCollection");

            collection.deleteOne(eq("_id", id));
        } catch (MongoException e) {
            logger.warn("Failed to delete note by ID: {}", id, e);
            return false;
        }
        return true;
    }

    public List<Tag> getByPart(String part) {
        logger.info("Getting tag by like part: {}", part);
        List<Tag> tagList = new ArrayList<>();
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("Banking-cluster");
            MongoCollection<Document> collection = database.getCollection("TagCollection");

            String regex = "^" + java.util.regex.Pattern.quote(part != null ? part : "") + ".*";
            Bson caseInsensitive = Filters.regex("tag", regex, "i");
            
            for (Document doc : collection.find(caseInsensitive)) {
                Tag packed = pack(doc);
                if (packed != null) {
                    tagList.add(packed);
                }
            }
            return tagList;
            
        } catch (MongoException e) {
            logger.warn("Failed to get tag by like part: {}", part, e);
        }

        return null;
    }

}
