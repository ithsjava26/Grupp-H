package grupp_h.embedding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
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

        return createEmbeddings(List.of(text)).get(0);
    }

    // Skickar flera texter i ett enda API-anrop.
    // Resultatet kommer i samma ordning som texterna i listan.
    public List<List<Double>> createEmbeddings(List<String> texts)
            throws IOException, InterruptedException {

        String apiKey = System.getenv("OPENROUTER_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "OPENROUTER_API_KEY is missing!"
            );
        }

        if (texts == null || texts.isEmpty()) {
            return List.of();
        }

        ArrayNode input = objectMapper.createArrayNode();
        for (String text : texts) {
            if (text == null || text.isBlank()) {
                throw new IllegalArgumentException(
                        "Text cannot be empty!"
                );
            }
            input.add(text);
        }

        var requestBody = objectMapper.createObjectNode();

        requestBody.put("model", MODEL);
        requestBody.set("input", input);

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

        // Svaren kan komma i annan ordning, så vi använder "index" för att placera dem rätt.
        List<List<Double>> result =
                new ArrayList<>(Collections.nCopies(texts.size(), (List<Double>) null));

        for (JsonNode item : data) {

            int index = item.path("index").asInt(-1);
            JsonNode embeddingNode = item.path("embedding");

            if (index < 0 || index >= texts.size() || !embeddingNode.isArray()) {
                throw new IOException("Invalid embedding response!");
            }

            List<Double> embedding = new ArrayList<>();
            for (JsonNode value : embeddingNode) {
                embedding.add(value.asDouble());
            }

            result.set(index, embedding);
        }

        for (List<Double> embedding : result) {
            if (embedding == null) {
                throw new IOException("Missing embedding in response!");
            }
        }

        return result;
    }
}