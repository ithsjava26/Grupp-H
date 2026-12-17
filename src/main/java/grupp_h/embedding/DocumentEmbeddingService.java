package grupp_h.embedding;

import grupp_h.model.Chunk;
import grupp_h.model.TextDocument;
import grupp_h.search.Chunker;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DocumentEmbeddingService {

    private final Chunker chunker;
    private final EmbeddingService embeddingService;

    public DocumentEmbeddingService() {
        this.chunker = new Chunker();
        this.embeddingService = new EmbeddingService();
    }

    public List<Chunk> processDocument(TextDocument document)
            throws IOException, InterruptedException {

        List<String> textChunks = chunker.splitText(document.content());

        List<Chunk> chunks = new ArrayList<>();

        for (int i = 0; i < textChunks.size(); i++) {

            String text = textChunks.get(i);

            double[] embedding =
                    embeddingService.generateEmbedding(text);

            Chunk chunk = new Chunk(text, embedding, document, i);

            chunks.add(chunk);
        }

        return chunks;
    }
}