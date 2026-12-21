package grupp_h.database;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import grupp_h.model.TextDocument;
import org.bson.Document;

public class DocumentRepository {

    // De tre möjliga utfallen när ett dokument sparas.
    public enum SaveResult { IMPORTED, UPDATED, SKIPPED }

    private final MongoCollection<Document> collection;

    public DocumentRepository(MongodbConnection connection) {
        // Hämtar collection "documents". Den skapas automatiskt första gången något sparas.
        this.collection = connection.getDatabase().getCollection("documents");
    }

    public SaveResult check(TextDocument doc) {
        // Samma innehåll finns redan: hoppa över, så att inget dubbleras.
        if (collection.find(Filters.eq("contentHash", doc.contentHash())).first() != null) {
            return SaveResult.SKIPPED;
        }

        // Samma fil finns men innehållet har ändrats.
        if (collection.find(Filters.eq("path", doc.path())).first() != null) {
            return SaveResult.UPDATED;
        }

        // Ny fil.
        return SaveResult.IMPORTED;
    }

    public SaveResult save(TextDocument doc) {
        SaveResult result = check(doc);

        if (result == SaveResult.UPDATED) {
            collection.replaceOne(Filters.eq("path", doc.path()), toMongoDocument(doc));
        } else if (result == SaveResult.IMPORTED) {
            collection.insertOne(toMongoDocument(doc));
        }
        return result;
    }

    // Gör om TextDocument till ett MongoDB-dokument med samma fältnamn.
    private Document toMongoDocument(TextDocument doc) {
        return new Document("fileName", doc.fileName())
                .append("path", doc.path())
                .append("fileType", doc.fileType())
                .append("content", doc.content())
                .append("contentHash", doc.contentHash())
                .append("importedAt", doc.importedAt());
    }
}
