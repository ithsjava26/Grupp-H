package grupp_h.embedding;

import grupp_h.model.Chunk;
import grupp_h.model.TextDocument;
import grupp_h.search.Chunker;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DocumentEmbeddingService {

    // Antal chunks per API-anrop. Håller anropen stora nog att vara effektiva,
    // men inte så stora att de blir för långsamma eller överskrider gränser.
    private static final int BATCH_SIZE = 100;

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

        for (int start = 0; start < textChunks.size(); start += BATCH_SIZE) {

            int end = Math.min(start + BATCH_SIZE, textChunks.size());
            List<String> batch = textChunks.subList(start, end);

            List<double[]> embeddings =
                    embeddingService.generateEmbeddings(batch);

            for (int i = 0; i < batch.size(); i++) {
                chunks.add(new Chunk(
                        batch.get(i),
                        embeddings.get(i),
                        document,
                        start + i
                ));
            }
        }

        return chunks;
    }
}