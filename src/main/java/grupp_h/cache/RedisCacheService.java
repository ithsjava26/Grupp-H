package grupp_h.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import grupp_h.model.Chunk;
import grupp_h.model.SearchResult;
import grupp_h.model.TextDocument;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class RedisCacheService implements AutoCloseable {

    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 6379;
    private static final long DEFAULT_TTL_SECONDS = 300;
    private static final int MAX_HISTORY = 15;

    private static final String HISTORY_KEY = "recent:queries";
    private static final String KEY_TOTAL_SEARCHES = "stats:searches:total";
    private static final String KEY_CACHE_HITS = "stats:cache:hits";
    private static final String KEY_CACHE_MISSES = "stats:cache:misses";
    private static final String KEY_IMPORTED_CHUNKS = "stats:chunks:imported";

    private final JedisPool pool;
    private final ObjectMapper mapper = new ObjectMapper();
    private final long ttlSeconds;

    private record CachedSearchResult(String text, double similarity, String fileName, int chunkIndex) {}

    public RedisCacheService() {
        this(System.getenv().getOrDefault("REDIS_HOST", DEFAULT_HOST),
                Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", String.valueOf(DEFAULT_PORT))),
                DEFAULT_TTL_SECONDS);
    }

    public RedisCacheService(String host, int port, long ttlSeconds) {
        this.pool = new JedisPool(host, port);
        this.ttlSeconds = ttlSeconds;
    }

    public Optional<List<SearchResult>> getCachedResults(String searchType, String query) {
        String key = buildResultCacheKey(searchType, query);
        try (Jedis jedis = pool.getResource()) {
            String json = jedis.get(key);
            if (json == null) {
                return Optional.empty();
            }
            List<CachedSearchResult> cached = mapper.readValue(json, new TypeReference<>() {});
            List<SearchResult> results = cached.stream()
                    .map(c -> {
                        TextDocument source = new TextDocument(c.fileName(),
                                "", "", "", "", null);
                        return new SearchResult(
                                new Chunk(c.text(), new double[0], source, c.chunkIndex()),
                                c.similarity()
                        );
                    })
                    .toList();
            return Optional.of(results);
        } catch (Exception e) {
            System.err.println("[Redis] Cache read failed: " + e.getMessage());
            return Optional.empty();
        }
    }

    public void cacheResults(String searchType, String query, List<SearchResult> results) {
        String key = buildResultCacheKey(searchType, query);
        try (Jedis jedis = pool.getResource()) {
            List<CachedSearchResult> dto = results.stream()
                    .map(r -> {
                        Chunk chunk = r.getChunk();
                        String fileName = chunk.getSourceDocument() != null
                                ? chunk.getSourceDocument().fileName()
                                : "unknown";
                        return new CachedSearchResult(
                                chunk.getText(),
                                r.getSimilarity(),
                                fileName,
                                chunk.getChunkIndex()
                        );
                    })
                    .toList();
            String json = mapper.writeValueAsString(dto);
            jedis.setex(key, ttlSeconds, json);
        } catch (Exception e) {
            System.err.println("[Redis] Cache write failed: " + e.getMessage());
        }
    }

    public Optional<double[]> getCachedEmbedding(String query) {
        String key = "cache:emb:" + normalize(query);
        try (Jedis jedis = pool.getResource()) {
            String json = jedis.get(key);
            if (json == null) {
                return Optional.empty();
            }
            return Optional.of(mapper.readValue(json, double[].class));
        } catch (Exception e) {
            System.err.println("Error while retrieving cached embedding: " + e.getMessage());
            return Optional.empty();
        }
    }

    public void cacheEmbedding(String query, double[] embedding) {
        String key = "cache:emb:" + normalize(query);
        try (Jedis jedis = pool.getResource()) {
            jedis.setex(key, ttlSeconds, mapper.writeValueAsString(embedding));
        } catch (Exception e) {
            System.err.println("Error while caching embedding: " + e.getMessage());
        }
    }

    public void incrementSearches() {
        incr(KEY_TOTAL_SEARCHES);
    }

    public void incrementCacheHits() {
        incr(KEY_CACHE_HITS);
    }

    public void incrementCacheMisses() {
        incr(KEY_CACHE_MISSES);
    }

    public void incrementImportedChunks(long count) {
        try (Jedis jedis = pool.getResource()) {
            jedis.incrBy(KEY_IMPORTED_CHUNKS, count);
        } catch (Exception e) {
            System.err.println("Error while incrementing imported chunks: " + e.getMessage());
        }
    }

    public record Stats(long totalSearches, long cacheHits, long cacheMisses, long importedChunks) {
    }

    public Stats getStats() {
        try (Jedis jedis = pool.getResource()) {
            return new Stats(
                    parseLong(jedis.get(KEY_TOTAL_SEARCHES)),
                    parseLong(jedis.get(KEY_CACHE_HITS)),
                    parseLong(jedis.get(KEY_CACHE_MISSES)),
                    parseLong(jedis.get(KEY_IMPORTED_CHUNKS))
            );
        } catch (Exception e) {
            System.err.println("Error while retrieving stats: " + e.getMessage());
            return new Stats(0, 0, 0, 0);
        }
    }

    public void recordQuery(String searchType, String query) {
        String entry = searchType.toUpperCase(Locale.ROOT) + ": " + query.trim();
        try (Jedis jedis = pool.getResource()) {
            jedis.lpush(HISTORY_KEY, entry);
            jedis.ltrim(HISTORY_KEY, 0, MAX_HISTORY - 1);
        } catch (Exception e) {
            System.err.println("Error while recording query: " + e.getMessage());
        }
    }

    public List<String> getHistory() {
        try (Jedis jedis = pool.getResource()) {
            return jedis.lrange(HISTORY_KEY, 0, MAX_HISTORY - 1);
        } catch (Exception e) {
            System.err.println("Error while retrieving history: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    private void incr(String key) {
        try (Jedis jedis = pool.getResource()) {
            jedis.incr(key);
        } catch (Exception e) {
            System.err.println("Error while incrementing searches: " + e.getMessage());
        }
    }

    private long parseLong(String value) {
        return value == null ? 0L : Long.parseLong(value);
    }

    private String buildResultCacheKey(String searchType, String query) {
        return "cache: " + normalize(searchType) + ":" + normalize(query);
    }

    private String normalize(String input) {
        return input.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public void close() {
        pool.close();
    }
}
