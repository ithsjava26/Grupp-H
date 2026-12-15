package grupp_h.model;

public class SearchResult {

    private Chunk chunk;
    private double similarity;

    public SearchResult(Chunk chunk, double similarity) {
        this.chunk = chunk;
        this.similarity = similarity;
    }

    public Chunk getChunk() {
        return chunk;
    }

    public double getSimilarity() {
        return similarity;
    }
}