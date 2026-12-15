package grupp_h.embedding;

import java.io.IOException;
import java.util.List;

public class EmbeddingService {

    private final OpenRouterClient openRouterClient;

    public EmbeddingService() {
        this.openRouterClient = new OpenRouterClient();
    }

    public double[] generateEmbedding(String text)
            throws IOException, InterruptedException {

        List<Double> embedding =
                openRouterClient.createEmbedding(text);

        return embedding.stream()
                .mapToDouble(Double::doubleValue)
                .toArray();
    }
}