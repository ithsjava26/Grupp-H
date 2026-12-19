package grupp_h.database;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import grupp_h.model.Chunk;
import grupp_h.model.TextDocument;

import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ChunkRepository implements AutoCloseable {

    private final MongodbConnection connection;
    private final MongoCollection<Document> collection;

    public ChunkRepository() {

        connection = new MongodbConnection();

        MongoDatabase database = connection.getDatabase();

        collection = database.getCollection("chunks");
    }


    public void saveChunks(List<Chunk> chunks) {

        if (chunks.isEmpty()) {
            return;
        }

        Set<String> paths = new HashSet<>();
        for (Chunk chunk : chunks) {
            paths.add(chunk.getSourceDocument().path());
        }
        for (String path : paths) {
            collection.deleteMany(Filters.eq("path", path));
        }

        List<Document> documents = new ArrayList<>();
        for (Chunk chunk : chunks) {
            documents.add(toDocument(chunk));
        }
        collection.insertMany(documents);
    }

    public List<Chunk> findAll() {

        List<Chunk> chunks = new ArrayList<>();
        for (Document document : collection.find()) {
            chunks.add(toChunk(document));
        }
        return chunks;
    }

    private Document toDocument(Chunk chunk) {

        TextDocument source = chunk.getSourceDocument();

        List<Double> embedding = new ArrayList<>();
        for (double value : chunk.getEmbedding()) {
            embedding.add(value);
        }

        return new Document()
                .append("text", chunk.getText())
                .append("embedding", embedding)
                .append("chunkIndex", chunk.getChunkIndex())
                .append("fileName", source.fileName())
                .append("path", source.path())
                .append("fileType", source.fileType())
                .append("contentHash", source.contentHash())
                .append("importedAt", Date.from(source.importedAt()));
    }

    private Chunk toChunk(Document document) {

        List<Double> stored = document.getList("embedding", Double.class);
        double[] embedding = stored.stream()
                .mapToDouble(Double::doubleValue)
                .toArray();


        TextDocument source = new TextDocument(
                document.getString("fileName"),
                document.getString("path"),
                document.getString("fileType"),
                "",
                document.getString("contentHash"),
                document.getDate("importedAt").toInstant()
        );

        return new Chunk(
                document.getString("text"),
                embedding,
                source,
                document.getInteger("chunkIndex")
        );
    }

    @Override
    public void close() {
        connection.close();
    }
}