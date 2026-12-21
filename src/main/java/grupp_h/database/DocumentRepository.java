package grupp_h.database;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import grupp_h.model.TextDocument;
import org.bson.Document;

// Sparar dokument i collection "documents" och ser till att samma fil inte sparas två gånger.
public class DocumentRepository {

    public enum SaveResult { IMPORTED, UPDATED, SKIPPED }

    private final MongoCollection<Document> collection;

    public DocumentRepository(MongodbConnection connection) {
        this.collection = connection.getDatabase().getCollection("documents");
    }

    // Kollar vad som skulle hända, utan att spara:
    // samma innehåll finns = SKIPPED, samma fil med nytt innehåll = UPDATED, annars IMPORTED.
    public SaveResult check(TextDocument doc) {
        if (collection.find(Filters.eq("contentHash", doc.contentHash())).first() != null) {
            return SaveResult.SKIPPED;
        }
        if (collection.find(Filters.eq("path", doc.path())).first() != null) {
            return SaveResult.UPDATED;
        }
        return SaveResult.IMPORTED;
    }

    // Sparar dokumentet: ersätter det gamla vid UPDATED, lägger till vid IMPORTED, gör inget vid SKIPPED.
    // CliApp anropar den först när embeddings är klara, så att inget halvfärdigt sparas.
    public SaveResult save(TextDocument doc) {
        SaveResult result = check(doc);

        if (result == SaveResult.UPDATED) {
            collection.replaceOne(Filters.eq("path", doc.path()), toMongoDocument(doc));
        } else if (result == SaveResult.IMPORTED) {
            collection.insertOne(toMongoDocument(doc));
        }
        return result;
    }

    private Document toMongoDocument(TextDocument doc) {
        return new Document("fileName", doc.fileName())
                .append("path", doc.path())
                .append("fileType", doc.fileType())
                .append("content", doc.content())
                .append("contentHash", doc.contentHash())
                .append("importedAt", doc.importedAt());
    }
}
