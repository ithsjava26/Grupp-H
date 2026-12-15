package grupp_h.search;

import grupp_h.model.Chunk;
import grupp_h.model.SearchResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class VectorSearchService {

    public List<SearchResult> search(
            double[] queryEmbedding,
            List<Chunk> chunks,
            int limit) {

        if (queryEmbedding == null || chunks == null) {
            throw new IllegalArgumentException(
                    "Query embedding and chunks cannot be null!"
            );
        }

        if (limit <= 0) {
            return List.of();
        }

        List<SearchResult> results = new ArrayList<>();

        for (Chunk chunk : chunks) {

            double similarity = SimilarityCalculator.cosineSimilarity(
                    queryEmbedding,
                    chunk.getEmbedding()
            );

            results.add(new SearchResult(chunk, similarity));
        }

        results.sort(
                Comparator.comparingDouble(SearchResult::getSimilarity)
                        .reversed()
        );

        return results.stream()
                .limit(limit)
                .toList();
    }
}