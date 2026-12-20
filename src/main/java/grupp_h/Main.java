package grupp_h;

import grupp_h.cache.RedisCacheService;
import grupp_h.cli.CliApp;
import grupp_h.database.DocumentRepository;
import grupp_h.database.MongodbConnection;
import grupp_h.embedding.EmbeddingService;
import grupp_h.importer.DocumentReader;
import grupp_h.search.Chunker;
import grupp_h.search.FullTextSearchService;
import grupp_h.search.VectorSearchService;

public class Main {
    public static void main(String[] args) {
        try (MongodbConnection mongo = new MongodbConnection();
             RedisCacheService redis = new RedisCacheService()) {

            CliApp app = new CliApp(
                    mongo.getDatabase(),
                    new DocumentRepository(mongo),
                    new DocumentReader(),
                    new Chunker(),
                    new EmbeddingService(),
                    new VectorSearchService(),
                    new FullTextSearchService(mongo),
                    redis
            );
            app.run();
        }
    }
}