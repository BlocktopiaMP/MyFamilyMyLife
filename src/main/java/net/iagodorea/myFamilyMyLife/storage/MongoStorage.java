package net.iagodorea.myFamilyMyLife.storage;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.WriteConcern;
import com.mongodb.client.*;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

public final class MongoStorage implements FamilyStorage {
    private final MongoClient client;
    private final MongoCollection<Document> collection;
    public MongoStorage(String uri, String database) {
        client = MongoClients.create(MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applyToClusterSettings(b -> b.serverSelectionTimeout(5, TimeUnit.SECONDS))
                .applyToSocketSettings(b -> b.connectTimeout(5, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS))
                .build());
        collection = client.getDatabase(database).getCollection("mfml_snapshot")
                .withWriteConcern(WriteConcern.MAJORITY.withWTimeout(10, TimeUnit.SECONDS));
    }
    public String read() {
        Document document = collection.find(new Document("_id", "families")).first();
        if (document == null) return "";
        String payload = document.getString("payload");
        if (payload == null) throw new IllegalStateException("Snapshot MongoDB sem payload");
        return payload;
    }
    public void write(String snapshot) {
        if (snapshot.getBytes(StandardCharsets.UTF_8).length > 15 * 1024 * 1024)
            throw new IllegalStateException("Snapshot excede o limite seguro de 15 MiB do MongoDB");
        collection.replaceOne(new Document("_id", "families"),
                new Document("_id", "families").append("payload", snapshot), new ReplaceOptions().upsert(true));
    }
    public void close() { client.close(); }
}
