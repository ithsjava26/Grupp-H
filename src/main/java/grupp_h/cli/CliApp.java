package grupp_h.cli;

import com.mongodb.client.MongoDatabase;
import grupp_h.cache.RedisCacheService;
import grupp_h.embedding.EmbeddingService;
import grupp_h.importer.DocumentReader;
import grupp_h.search.Chunker;
import grupp_h.search.VectorSearchService;

public class CliApp {

    private static final int DEFAULT_LIMIT = 5;

    private final MongoDatabase database;
    private final DocumentReader reader;
    private final Chunker chunker;
    private final EmbeddingService embeddingService;
    private final VectorSearchService vectorSearchService;
    private final RedisCacheService cache;

    public CliApp(MongoDatabase database, DocumentReader reader, Chunker chunker, EmbeddingService embeddingService,
                  VectorSearchService vectorSearchService, RedisCacheService cache) {
        this.database = database;
        this.reader = reader;
        this.chunker = chunker;
        this.embeddingService = embeddingService;
        this.vectorSearchService = vectorSearchService;
        this.cache = cache;
    }

    public void run() {
        printHelp();

        while (true) {
            String input = IO.readln("\n");
            if (input == null) {
                break;
            }
            input = input.trim();
            if (input.isEmpty()) {
                continue;
            }
            String[] parts = input.split("\\s+", 2);
            String command = parts[0].toLowerCase();
            String arg = parts.length > 1 ? parts[1].trim() : "";

            switch (command){
                case "import" -> handleImport(arg);
                case "vsearch" -> handleVectorSearch(arg);
                case "history" -> handleHistory();
                case "stats" -> handleStats();
                case "help" -> printHelp();
                case "exit" -> {
                    IO.println("Goodbye!");
                    return;
                }
                default -> IO.println("Unknown command. '" + command + "' Type 'help' for a list of commands.");
            }
        }
    }

    private void printHelp() {
        IO.println("""
                === Grupp-H NoSQL Search CLI ===
                Commands:
                  import <path>    Import a .txt/.md file or directory into MongoDB
                  vsearch <query>  Semantic vector search (cached in Redis)
                  history          Show recent queries from Redis
                  stats            Show Redis counters
                  help             Show this menu
                  exit             Quit the application""");
    }
}
