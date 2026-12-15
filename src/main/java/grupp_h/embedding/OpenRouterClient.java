package grupp_h.embedding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class OpenRouterClient {

    private static final String API_URL =
            "https://openrouter.ai/api/v1/embeddings";

    private static final String MODEL =
            "openai/text-embedding-3-small";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenRouterClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();

        this.objectMapper = new ObjectMapper();
    }

    public List<Double> createEmbedding(String text)
            throws IOException, InterruptedException {

        String apiKey = System.getenv("OPENROUTER_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "OPENROUTER_API_KEY is missing!"
            );
        }

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Text cannot be empty!"
            );
        }

        var requestBody = objectMapper.createObjectNode();

        requestBody.put("model", MODEL);
        requestBody.put("input", text);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(requestBody)
                ))
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IOException(
                    "OpenRouter error: HTTP "
                            + response.statusCode()
                            + " - " + response.body()
            );
        }

        JsonNode jsonResponse =
                objectMapper.readTree(response.body());

        JsonNode data = jsonResponse.path("data");

        if (!data.isArray() || data.isEmpty()) {
            throw new IOException("No embedding data received!");
        }

        JsonNode embeddingNode =
                data.get(0).path("embedding");

        if (!embeddingNode.isArray()) {
            throw new IOException("Invalid embedding response!");
        }

        List<Double> embedding = new ArrayList<>();

        for (JsonNode value : embeddingNode) {
            embedding.add(value.asDouble());
        }

        return embedding;
    }
}