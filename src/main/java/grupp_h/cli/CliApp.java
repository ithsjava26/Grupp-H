package grupp_h.cli;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import grupp_h.cache.RedisCacheService;
import grupp_h.database.DocumentRepository;
import grupp_h.embedding.EmbeddingService;
import grupp_h.importer.DocumentReader;
import grupp_h.model.Chunk;
import grupp_h.model.FullTextResult;
import grupp_h.model.SearchResult;
import grupp_h.model.TextDocument;
import grupp_h.search.Chunker;
import grupp_h.search.FullTextSearchService;
import grupp_h.search.VectorSearchService;
import org.bson.Document;
import grupp_h.database.DocumentRepository.SaveResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class CliApp {

    private static final int DEFAULT_LIMIT = 5;

    private final FullTextSearchService fullTextSearchService;
    private final DocumentRepository documentRepository;
    private final MongoDatabase database;
    private final DocumentReader reader;
    private final Chunker chunker;
    private final EmbeddingService embeddingService;
    private final VectorSearchService vectorSearchService;
    private final RedisCacheService cache;

    public CliApp(MongoDatabase database,
                  DocumentRepository documentRepository,
                  DocumentReader reader,
                  Chunker chunker,
                  EmbeddingService embeddingService,
                  VectorSearchService vectorSearchService,
                  FullTextSearchService fullTextSearchService,
                  RedisCacheService cache) {
        this.database = database;
        this.documentRepository = documentRepository;
        this.reader = reader;
        this.chunker = chunker;
        this.embeddingService = embeddingService;
        this.vectorSearchService = vectorSearchService;
        this.fullTextSearchService = fullTextSearchService;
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
                case "search" -> handleFullTextSearch(arg);
                case "export" -> handleExport(arg);
                case "exit" -> {
                    IO.println("Goodbye!");
                    return;
                }
                default -> IO.println("Unknown command. '" + command + "' Type 'help' for a list of commands.");
            }
        }
    }

    private void handleFullTextSearch(String query) {
        if (query.isBlank()) {
            IO.println("Usage: search <words>");
            return;
        }

        // Sparar sökningen i historiken och räknar den, precis som vsearch.
        cache.recordQuery("search", query);
        cache.incrementSearches();

        List<FullTextResult> results = fullTextSearchService.search(query);
        if (results.isEmpty()) {
            IO.println("No results found.");
            return;
        }

        // Skriver ut varje träff med poäng, filnamn och förhandsvisning.
        for (int i = 0; i < results.size(); i++) {
            FullTextResult r = results.get(i);
            System.out.printf("%d. [score: %.4f] (%s) %s%n",
                    i + 1, r.score(), r.fileName(), r.preview());
        }
    }

    // Exporterar hela dokumentet från MongoDB till en mapp på datorn.
    // Användning: export <filnamn> <mapp>, t.ex. export horror.txt C:\Users\...\Desktop
    private void handleExport(String arg) {
        int split = arg.lastIndexOf(' ');
        if (arg.isBlank() || split < 0) {
            IO.println("Usage: export <filnamn> <mapp>");
            return;
        }

        String fileName = arg.substring(0, split).trim();
        String destination = arg.substring(split + 1).trim();

        MongoCollection<Document> documents = database.getCollection("documents");
        Document doc = documents.find(Filters.eq("fileName", fileName)).first();
        if (doc == null) {
            IO.println("No document named '" + fileName + "' in MongoDB. Use 'search' to find the exact name.");
            return;
        }

        String content = doc.getString("content");
        try {
            Path folder = Path.of(destination);
            Files.createDirectories(folder);
            Path target = folder.resolve(fileName);
            Files.writeString(target, content, StandardCharsets.UTF_8);
            IO.println("Exported: " + target.toAbsolutePath());
        } catch (IOException e) {
            IO.println("Export error: " + e.getMessage());
        }
    }

    private void handleImport(String rawPath) {
        if (rawPath.isBlank()) {
            IO.println("Please provide a path to import.");
            return;
        }

        MongoCollection<Document> chunksCol = database.getCollection("chunks");

        try {
            List<TextDocument> documents = reader.readAll(Path.of(rawPath));
            int importedDocs = 0;
            int updatedDocs = 0;
            int skippedDocs = 0;
            long totalChunks = 0;

            for (TextDocument doc : documents) {
                SaveResult result = documentRepository.check(doc);

                if (result == SaveResult.SKIPPED) {
                    IO.println("Skipped (unchanged duplicate): " + doc.fileName());
                    skippedDocs++;
                    continue;
                }

                if (result == SaveResult.UPDATED) {
                    updatedDocs++;
                } else {
                    importedDocs++;
                }

                // Skapa alla chunks i minnet först. Om embedding misslyckas
                // rörs de gamla chunks i databasen inte.
                List<String> textChunks = chunker.splitText(doc.content());
                List<Document> newChunks = new ArrayList<>();
                for (int i = 0; i < textChunks.size(); i++) {
                    String text = textChunks.get(i);
                    double[] embedding = embeddingService.generateEmbedding(text);
                    List<Double> vectorList = Arrays.stream(embedding).boxed().toList();

                    newChunks.add(new Document()
                            .append("path", doc.path())
                            .append("fileName", doc.fileName())
                            .append("chunkIndex", i)
                            .append("text", text)
                            .append("embedding", vectorList));
                }

                // Ta bort gamla chunks för just denna sökväg (inte alla filer med samma namn).
                chunksCol.deleteMany(Filters.eq("path", doc.path()));
                if (result == SaveResult.UPDATED) {
                    // Äldre chunks utan "path" rensas via filnamn, men bara om de saknar path.
                    chunksCol.deleteMany(Filters.and(
                            Filters.eq("fileName", doc.fileName()),
                            Filters.exists("path", false)));
                }

                if (!newChunks.isEmpty()) {
                    chunksCol.insertMany(newChunks);
                }
                totalChunks += newChunks.size();

                documentRepository.save(doc);

                String action = (result == SaveResult.UPDATED) ? "Updated" : "Imported";
                IO.println(action + ": " + doc.fileName() + " (" + textChunks.size() + " chunks)");
            }

            if (totalChunks > 0) {
                cache.incrementImportedChunks(totalChunks);
            }
            System.out.printf("Done. Imported %d, updated %d, skipped %d (%d chunks saved).%n",
                    importedDocs, updatedDocs, skippedDocs, totalChunks);

        } catch (Exception e) {
            IO.println("Import Error: " + e.getMessage());
        }
    }

    private void handleVectorSearch(String query){
        if (query.isBlank()){
            IO.println("Usage: vsearch <query>");
            return;
        }

        cache.recordQuery("vsearch", query);
        cache.incrementSearches();

        Optional<List<SearchResult>> cached = cache.getCachedResults("vsearch", query);
        if(cached.isPresent()){
            cache.incrementCacheHits();
            printResults(cached.get(), "HIT (Redis cache)");
            return;
        }
        cache.incrementCacheMisses();
        try{
            double[] queryEmbedding;
            Optional<double[]> cachedEmb = cache.getCachedEmbedding(query);
            if (cachedEmb.isPresent()){
                queryEmbedding = cachedEmb.get();
            } else {
                queryEmbedding = embeddingService.generateEmbedding(query);
                cache.cacheEmbedding(query, queryEmbedding);
            }

            List<Chunk> chunks = loadChunksFromMongo();
            if(chunks.isEmpty()){
                IO.println("No chunks found in MongoDB. Run 'import <path>' to import a file or directory");
                return;
            }

            List<SearchResult> results = vectorSearchService.search(queryEmbedding, chunks, DEFAULT_LIMIT);

            cache.cacheResults("vsearch", query, results);
            printResults(results, "MISS (MongoDB)");

        }catch (Exception e){
            IO.println("An error occurred during vector search: " + e.getMessage());
        }
    }

    private List<Chunk> loadChunksFromMongo() {
        MongoCollection<Document> chunksCol = database.getCollection("chunks");
        List<Chunk> chunks = new ArrayList<>();
        for (Document d : chunksCol.find()) {
            String text = d.getString("text");
            String fileName = d.getString("fileName");
            Integer chunkIndex = d.getInteger("chunkIndex", 0);
            List<Double> vectorList = d.getList("embedding", Double.class);

            if (text != null && vectorList != null) {
                double[] vector = vectorList.stream().mapToDouble(Double::doubleValue).toArray();
                TextDocument source = new TextDocument(
                        fileName != null ? fileName : "unknown", "",
                        "", "", "", null
                );
                chunks.add(new Chunk(text, vector, source, chunkIndex));
            }
        }
        return chunks;
    }

    private void handleHistory(){
        List<String> history = cache.getHistory();
        if(history.isEmpty()){
            IO.println("No search history yet.");
            return;
        }
        IO.println("=== Recent Queries ===");
        for (int i = 0; i < history.size(); i++){
            IO.println((i+1) + ". " + history.get(i));
        }
    }

    private void handleStats(){
        RedisCacheService.Stats stats = cache.getStats();
        IO.println("=== Redis Stats ===");
        IO.println("Total searches : " + stats.totalSearches());
        IO.println("Total cache hits : " + stats.cacheHits());
        IO.println("Total cache misses : " + stats.cacheMisses());
        IO.println("Imported chunks : " + stats.importedChunks());
    }

    private void printResults(List<SearchResult> results, String sourceLabel){
        IO.println("Source: " + sourceLabel);
        if(results.isEmpty()){
            IO.println("No results found.");
            return;
        }
        for (int i = 0; i < results.size(); i++) {
            SearchResult r = results.get(i);
            Chunk chunk = r.getChunk();
            String fileName = chunk.getSourceDocument() != null
                    ? chunk.getSourceDocument().fileName()
                    : "unknown";
            String snippet = chunk.getText().replaceAll("\\s+", " ").trim();
            if (snippet.length() > 160) {
                snippet = snippet.substring(0, 160) + "...";
            }
            System.out.printf("%d. [score: %.4f] (%s, chunk #%d) %s%n",
                    i + 1, r.getSimilarity(), fileName, chunk.getChunkIndex(), snippet);
        }
    }

    private void printHelp() {
        IO.println("""
                === Grupp-H NoSQL Search CLI ===
                Commands:
                  import <path>           Import a .txt/.md file or directory into MongoDB
                  vsearch <query>         Semantic vector search (cached in Redis)
                  search <words>          Full-text search on words or phrases
                  export <file> <folder>  Save a full document from MongoDB to a folder
                  history                 Show recent queries from Redis
                  stats                   Show Redis counters
                  help                    Show this menu
                  exit                    Quit the application""");
    }
}