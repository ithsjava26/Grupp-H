package grupp_h.database;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

// Ansluter till MongoDB i Docker. Skapas en gång i Main och delas av klasserna som läser och sparar.
public class MongodbConnection implements AutoCloseable {

    private static final String DEFAULT_URL = "mongodb://localhost:27017/?directConnection=true";
    private static final String DATABASE_NAME = "grupp_h";

    private final MongoClient client;
    private final MongoDatabase database;

    // Ansluter till MONGODB_URL om den är satt, annars till standardadressen.
    public MongodbConnection() {
        String url = System.getenv("MONGODB_URL");
        if (url == null || url.isBlank()) {
            url = DEFAULT_URL;
        }
        this.client = MongoClients.create(url);
        this.database = client.getDatabase(DATABASE_NAME);
    }

    public MongoDatabase getDatabase() {
        return database;
    }

    @Override
    public void close() {
        client.close();
    }
}
