package grupp_h.database;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

public class MongodbConnection implements AutoCloseable {

    // Adressen till MongoDB i Docker.
    private static final String DEFAULT_URL = "mongodb://localhost:27017/?directConnection=true";
    // Namnet på databasen i MongoDB.
    private static final String DATABASE_NAME = "grupp_h";

    private final MongoClient client;
    private final MongoDatabase database;

    public MongodbConnection() {
        // Använd MONGODB_URL om den är satt, annars standardadressen.
        String url = System.getenv("MONGODB_URL");
        if (url == null || url.isBlank()) {
            url = DEFAULT_URL;
        }
        // Anslut och välj databasen.
        this.client = MongoClients.create(url);
        this.database = client.getDatabase(DATABASE_NAME);
    }

    // Används av andra klasser för att läsa och spara i databasen.
    public MongoDatabase getDatabase() {
        return database;
    }

    // Stänger anslutningen.
    @Override
    public void close() {
        client.close();
    }
}
