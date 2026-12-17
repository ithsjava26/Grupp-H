package grupp_h.search;

import java.util.ArrayList;
import java.util.List;

public class Chunker {

    private static final int CHUNK_SIZE = 1500;
    private static final int OVERLAP = 50;

    public List<String> splitText(String text) {

        List<String> chunks = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return chunks;
        }

        int start = 0;

        while (start < text.length()) {

            int end = Math.min(
                    start + CHUNK_SIZE,
                    text.length()
            );

            chunks.add(text.substring(start, end));

            if (end == text.length()) {
                break;
            }

            start = end - OVERLAP;
        }

        return chunks;
    }
}