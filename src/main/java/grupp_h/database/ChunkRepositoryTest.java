package grupp_h.database;

import grupp_h.model.Chunk;
import grupp_h.model.TextDocument;

import java.time.Instant;
import java.util.List;

public class ChunkRepositoryTest {

    // Unik sökväg för testet, så att det inte krockar med riktiga dokument.
    private static final String PATH = "testdata/chunk-repo-test.txt";

    public static void main(String[] args) {

        TextDocument doc = new TextDocument(
                "chunk-repo-test.txt", PATH, "txt", "", "hash-1", Instant.now());

        List<Chunk> chunks = List.of(
                new Chunk("first part", new double[]{1, 0, 0}, doc, 0),
                new Chunk("second part", new double[]{0, 1, 0}, doc, 1));

        try (ChunkRepository repo = new ChunkRepository()) {

            // Samma fil sparas två gånger: det ska inte bli 4 chunks.
            repo.saveChunks(chunks);
            repo.saveChunks(chunks);
            int afterDouble = countFor(repo, PATH);
            check("efter två sparningar ska det finnas 2 chunks", afterDouble == 2, afterDouble);

            // Filen ändras: gamla chunks ska ersättas med den nya versionen.
            TextDocument updated = new TextDocument(
                    "chunk-repo-test.txt", PATH, "txt", "", "hash-2", Instant.now());
            repo.saveChunks(List.of(
                    new Chunk("new text", new double[]{0, 0, 1}, updated, 0)));

            int afterUpdate = countFor(repo, PATH);
            check("efter uppdatering ska endast 1 chunk finnas", afterUpdate == 1, afterUpdate);

            String text = repo.findAll().stream()
                    .filter(c -> c.getSourceDocument().path().equals(PATH))
                    .findFirst()
                    .map(Chunk::getText)
                    .orElse("");
            check("kvarvarande chunk ska vara den nya", "new text".equals(text), text);
        }
    }

    private static int countFor(ChunkRepository repo, String path) {
        return (int) repo.findAll().stream()
                .filter(c -> c.getSourceDocument().path().equals(path))
                .count();
    }

    private static void check(String name, boolean ok, Object actual) {
        System.out.println((ok ? "PASS: " : "FAIL: ") + name + " (faktiskt: " + actual + ")");
        if (!ok) {
            System.exit(1);
        }
    }
}