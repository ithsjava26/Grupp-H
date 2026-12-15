package grupp_h.embedding;

public class EmbeddingTest {

    public static void main(String[] args) {

        EmbeddingService embeddingService = new EmbeddingService();

        try {
            String text = "Java is a programming language";

            double[] embedding =
                    embeddingService.generateEmbedding(text);

            System.out.println("Embedding generated successfully!");
            System.out.println("Vector dimensions: " + embedding.length);

        } catch (Exception e) {
            System.out.println("Error generating embedding:");
            System.out.println(e.getMessage());
        }
    }
}
