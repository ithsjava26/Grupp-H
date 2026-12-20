package grupp_h.search;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits text into overlapping chunks of roughly CHUNK_SIZE characters.
 *
 * Chunks end and start at whitespace, so no word is cut in half. The overlap
 * is about 13 % of the chunk size (200 of 1500 characters), which is inside
 * the 10–15 % range from the assignment. The size is in characters, not tokens:
 * 1500 characters is about 350–400 tokens for English or Swedish text.
 */
public class Chunker {

    public static final int CHUNK_SIZE = 1500;
    public static final int OVERLAP = 200;

    private final int chunkSize;
    private final int overlap;

    public Chunker() {
        this(CHUNK_SIZE, OVERLAP);
    }

    Chunker(int chunkSize, int overlap) {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("chunkSize must be > 0");
        }
        if (overlap < 0 || overlap >= chunkSize) {
            throw new IllegalArgumentException("overlap must be >= 0 and < chunkSize");
        }
        this.chunkSize = chunkSize;
        this.overlap = overlap;
    }

    public List<String> splitText(String text) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return chunks;
        }

        int length = text.length();
        int start = 0;

        while (start < length) {
            int end = Math.min(start + chunkSize, length);

            // Cut at the last whitespace inside the window, if the text continues.
            if (end < length) {
                int cut = lastWhitespace(text, start, end);
                if (cut > start) {
                    end = cut;
                }
            }

            String chunk = text.substring(start, end).strip();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }

            if (end >= length) {
                break;
            }

            start = nextStart(text, start, end);
        }
        return chunks;
    }

    /** Index of the last whitespace in (start, end), or -1 if there is none. */
    private static int lastWhitespace(String text, int start, int end) {
        for (int i = end - 1; i > start; i--) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Where the next chunk starts: `overlap` characters before the current end,
     * moved forward to the start of a word. Always moves forward, so the loop ends.
     */
    private int nextStart(String text, int start, int end) {
        int next = end - overlap;
        if (next <= start) {
            return end;
        }
        // Move forward until next is at the start of a word.
        while (next < end && !Character.isWhitespace(text.charAt(next - 1))) {
            next++;
        }
        // Skip whitespace so the next chunk does not begin with a space.
        while (next < end && Character.isWhitespace(text.charAt(next))) {
            next++;
        }
        return next;
    }
}