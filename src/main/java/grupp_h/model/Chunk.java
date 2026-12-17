package grupp_h.model;

public class Chunk {

    private String text;
    private double[] embedding;
    private TextDocument sourceDocument;
    private int chunkIndex;

    public Chunk(String text, double[] embedding,
                 TextDocument sourceDocument, int chunkIndex) {
        this.text = text;
        this.embedding = embedding;
        this.sourceDocument = sourceDocument;
        this.chunkIndex = chunkIndex;
    }

    public String getText() {
        return text;
    }

    public double[] getEmbedding() {
        return embedding;
    }

    public TextDocument getSourceDocument() {
        return sourceDocument;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }
}