package grupp_h.search;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkerTest {

    private static String numberedWords(int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(i -> "w" + i)
                .collect(Collectors.joining(" "));
    }

    @Test
    void blankOrNullTextGivesNoChunks() {
        Chunker chunker = new Chunker();
        assertEquals(List.of(), chunker.splitText(null));
        assertEquals(List.of(), chunker.splitText("  \n\t "));
    }

    @Test
    void shortTextGivesOneChunk() {
        assertEquals(List.of("Java is fun."), new Chunker().splitText("Java is fun."));
    }

    @Test
    void chunksNeverExceedChunkSize() {
        List<String> chunks = new Chunker(50, 10).splitText(numberedWords(500));
        assertTrue(chunks.size() > 1);
        for (String chunk : chunks) {
            assertTrue(chunk.length() <= 50, "too long: " + chunk.length());
        }
    }

    @Test
    void noChunkStartsOrEndsInTheMiddleOfAWord() {
        List<String> chunks = new Chunker(50, 10).splitText(numberedWords(500));
        for (String chunk : chunks) {
            assertTrue(chunk.matches("w\\d+( w\\d+)*"), "cut word in: '" + chunk + "'");
        }
    }

    @Test
    void consecutiveChunksOverlap() {
        List<String> chunks = new Chunker(50, 10).splitText(numberedWords(500));
        for (int i = 0; i + 1 < chunks.size(); i++) {
            String firstWordOfNext = chunks.get(i + 1).split(" ")[0];
            List<String> wordsOfCurrent = List.of(chunks.get(i).split(" "));
            assertTrue(wordsOfCurrent.contains(firstWordOfNext),
                    "no overlap between chunk " + i + " and " + (i + 1));
        }
    }

    @Test
    void allWordsAreCovered() {
        List<String> chunks = new Chunker(50, 10).splitText(numberedWords(500));
        assertTrue(chunks.get(0).startsWith("w1 "));
        assertTrue(chunks.get(chunks.size() - 1).endsWith(" w500"));
    }

    @Test
    void defaultOverlapIsInsideTheAssignmentRange() {
        double ratio = (double) Chunker.OVERLAP / Chunker.CHUNK_SIZE;
        assertTrue(ratio >= 0.10 && ratio <= 0.15, "ratio was " + ratio);
    }

    @Test
    void noBlankChunks() {
        List<String> chunks = new Chunker(20, 5).splitText("a   b   c   " + " ".repeat(100) + "d");
        assertFalse(chunks.stream().anyMatch(String::isBlank));
    }

    @Test
    void rejectsInvalidSettings() {
        assertThrows(IllegalArgumentException.class, () -> new Chunker(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Chunker(10, 10));
        assertThrows(IllegalArgumentException.class, () -> new Chunker(10, -1));
    }
}