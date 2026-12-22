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

        return generateEmbeddings(List.of(text)).get(0);
    }

    // Skapar embeddings för flera texter med ett enda API-anrop.
    public List<double[]> generateEmbeddings(List<String> texts)
            throws IOException, InterruptedException {

        return openRouterClient.createEmbeddings(texts);
    }
}