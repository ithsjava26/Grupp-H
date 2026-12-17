package grupp_h.search;

import grupp_h.embedding.DocumentEmbeddingService;
import grupp_h.model.Chunk;
import grupp_h.model.SearchResult;
import grupp_h.model.TextDocument;

import java.time.Instant;
import java.util.List;

public class DocumentSearchTest {

    public static void main(String[] args) {


        TextDocument document = new TextDocument(
                "java.txt",
                "testdata/java.txt",
                "txt",
                "Java is a programming language. " +
                        "Java is used for backend development. " +
                        "Spring Boot is a popular Java framework.",
                "test-hash",
                Instant.now()
        );

        try {

            DocumentEmbeddingService embeddingService =
                    new DocumentEmbeddingService();

            List<Chunk> chunks =
                    embeddingService.processDocument(document);


            DocumentSearchService searchService =
                    new DocumentSearchService();


            String query = "What is Java used for?";

            List<SearchResult> results =
                    searchService.search(query, chunks, 3);


            System.out.println("Search results:");

            for (SearchResult result : results) {
                System.out.println("--------------------");
                System.out.println("Text: " + result.getChunk().getText());
                System.out.println("Similarity: " + result.getSimilarity());
                System.out.println("File: " +
                        result.getChunk().getSourceDocument().fileName());
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}