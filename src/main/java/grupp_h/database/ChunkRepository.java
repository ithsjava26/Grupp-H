package grupp_h.database;

import grupp_h.model.Chunk;
import grupp_h.model.TextDocument;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;

import org.bson.Document;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ChunkRepository implements AutoCloseable {

    private final MongodbConnection connection;
    private final MongoCollection<Document> collection;

    public ChunkRepository() {

        connection = new MongodbConnection();

        MongoDatabase database = connection.getDatabase();

        collection = database.getCollection("chunks");
    }

    public void saveChunks(List<Chunk> chunks) {

        for (Chunk chunk : chunks) {

            TextDocument source = chunk.getSourceDocument();

            List<Double> embedding = new ArrayList<>();

            for (double value : chunk.getEmbedding()) {
                embedding.add(value);
            }

            Document document = new Document()
                    .append("text", chunk.getText())
                    .append("embedding", embedding)
                    .append("chunkIndex", chunk.getChunkIndex())
                    .append("fileName", source.fileName())
                    .append("path", source.path())
                    .append("fileType", source.fileType())
                    .append("contentHash", source.contentHash())
                    .append("importedAt", Date.from(source.importedAt()));

            collection.insertOne(document);
        }
    }

    @Override
    public void close() {
        connection.close();
    }
}