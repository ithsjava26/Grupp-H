package grupp_h.search;

import grupp_h.model.Chunk;
import grupp_h.model.SearchResult;
import grupp_h.model.TextDocument;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VectorSearchServiceTest {

    private final VectorSearchService service = new VectorSearchService();
    private final TextDocument doc =
            new TextDocument("a.txt", "testdata/a.txt", "txt", "", "hash", Instant.EPOCH);

    private Chunk chunk(String text, double[] embedding, int index) {
        return new Chunk(text, embedding, doc, index);
    }

    @Test
    void resultsAreSortedByHighestSimilarityFirst() {
        List<Chunk> chunks = List.of(
                chunk("orthogonal", new double[]{0, 1}, 0),
                chunk("identical", new double[]{1, 0}, 1),
                chunk("close", new double[]{1, 1}, 2));

        List<SearchResult> results = service.search(new double[]{1, 0}, chunks, 3);

        assertEquals("identical", results.get(0).getChunk().getText());
        assertEquals("close", results.get(1).getChunk().getText());
        assertEquals("orthogonal", results.get(2).getChunk().getText());
        assertEquals(1.0, results.get(0).getSimilarity(), 1e-9);
    }

    @Test
    void limitCapsTheNumberOfResults() {
        List<Chunk> chunks = List.of(
                chunk("a", new double[]{1, 0}, 0),
                chunk("b", new double[]{0, 1}, 1),
                chunk("c", new double[]{1, 1}, 2));

        assertEquals(2, service.search(new double[]{1, 0}, chunks, 2).size());
    }

    @Test
    void limitLargerThanChunkCountReturnsAllChunks() {
        List<Chunk> chunks = List.of(
                chunk("a", new double[]{1, 0}, 0),
                chunk("b", new double[]{0, 1}, 1));

        assertEquals(2, service.search(new double[]{1, 0}, chunks, 10).size());
    }

    @Test
    void nonPositiveLimitReturnsEmptyList() {
        List<Chunk> chunks = List.of(chunk("a", new double[]{1, 0}, 0));

        assertTrue(service.search(new double[]{1, 0}, chunks, 0).isEmpty());
        assertTrue(service.search(new double[]{1, 0}, chunks, -1).isEmpty());
    }

    @Test
    void emptyChunkListReturnsEmptyList() {
        assertTrue(service.search(new double[]{1, 0}, List.of(), 5).isEmpty());
    }

    @Test
    void nullInputsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.search(null, List.of(), 1));
        assertThrows(IllegalArgumentException.class,
                () -> service.search(new double[]{1, 0}, null, 1));
    }

    @Test
    void chunkWithDifferentDimensionIsRejected() {
        List<Chunk> chunks = List.of(chunk("bad", new double[]{1, 0, 0}, 0));

        assertThrows(IllegalArgumentException.class,
                () -> service.search(new double[]{1, 0}, chunks, 1));
    }

    @Test
    void chunkWithZeroEmbeddingRanksLast() {
        List<Chunk> chunks = List.of(
                chunk("zero", new double[]{0, 0}, 0),
                chunk("real", new double[]{1, 1}, 1));

        List<SearchResult> results = service.search(new double[]{1, 0}, chunks, 2);

        assertEquals("real", results.get(0).getChunk().getText());
        assertEquals("zero", results.get(1).getChunk().getText());
        assertEquals(0.0, results.get(1).getSimilarity(), 1e-9);
    }

    @Test
    void resultKeepsTheOriginalChunkObject() {
        Chunk original = chunk("x", new double[]{1, 0}, 7);

        SearchResult result = service.search(new double[]{1, 0}, List.of(original), 1).getFirst();

        assertSame(original, result.getChunk());
        assertEquals(7, result.getChunk().getChunkIndex());
        assertNotNull(result.getChunk().getSourceDocument());
    }
}