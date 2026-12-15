package grupp_h.model;

public class Chunk {

    private String text;
    private double[] embedding;

    public Chunk(String text, double[] embedding) {
        this.text = text;
        this.embedding = embedding;
    }

    public String getText() {
        return text;
    }

    public double[] getEmbedding() {
        return embedding;
    }
}