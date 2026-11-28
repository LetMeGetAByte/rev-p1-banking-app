package com.lmgbgpatr.dao.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

public class MongoConfig {
    public static void main(String[] args) {
        String uri = "***REMOVED***";
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase("sample_mflix");
            MongoCollection<Document> collection = database.getCollection("movies");
            Document doc = collection.find(new Document("title", "Back to the Future")).first();
            System.out.println(doc != null ? doc.toJson() : "No matching documents found.");
        }
    }
}