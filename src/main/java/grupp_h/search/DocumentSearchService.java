package grupp_h.search;

import grupp_h.embedding.EmbeddingService;
import grupp_h.model.Chunk;
import grupp_h.model.SearchResult;

import java.io.IOException;
import java.util.List;

public class DocumentSearchService {

    private final EmbeddingService embeddingService;
    private final VectorSearchService vectorSearchService;

    public DocumentSearchService() {
        this.embeddingService = new EmbeddingService();
        this.vectorSearchService = new VectorSearchService();
    }

    public List<SearchResult> search(
            String query,
            List<Chunk> chunks,
            int limit
    ) throws IOException, InterruptedException {


        double[] queryEmbedding =
                embeddingService.generateEmbedding(query);


        return vectorSearchService.search(
                queryEmbedding,
                chunks,
                limit
        );
    }
}