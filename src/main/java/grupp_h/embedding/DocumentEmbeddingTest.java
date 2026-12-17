package grupp_h.embedding;

import grupp_h.model.Chunk;
import grupp_h.model.TextDocument;

import java.time.Instant;
import java.util.List;

public class DocumentEmbeddingTest {

    public static void main(String[] args) {

        TextDocument document = new TextDocument(
                "test.txt",
                "testdata/test.txt",
                "txt",
                "Java is a programming language. Java is used for backend development.",
                "test-hash",
                Instant.now()
        );

        DocumentEmbeddingService service =
                new DocumentEmbeddingService();

        try {
            List<Chunk> chunks = service.processDocument(document);

            System.out.println("Document processed successfully!");
            System.out.println("Number of chunks: " + chunks.size());

            for (Chunk chunk : chunks) {
                System.out.println("Chunk: " + chunk.getText());
                System.out.println("Source: "
                        + chunk.getSourceDocument().fileName());
                System.out.println("Index: " + chunk.getChunkIndex());
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}