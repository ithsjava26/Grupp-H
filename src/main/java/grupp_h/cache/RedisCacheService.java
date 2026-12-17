package grupp_h.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import grupp_h.model.Chunk;
import grupp_h.model.SearchResult;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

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

    private record CachedSearchResult (String text, double similarity){}

    public RedisCacheService(){
        this(System.getenv().getOrDefault("REDIS_HOST", DEFAULT_HOST),
                Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", String.valueOf(DEFAULT_PORT))),
                DEFAULT_TTL_SECONDS);
    }

    public RedisCacheService(String host, int port, long ttlSeconds){
        this.pool = new JedisPool(host, port);
        this.ttlSeconds = ttlSeconds;
    }

    public Optional<List<SearchResult>> getCachedResults(String searchType, String query){
        String key = buildResultCacheKey(searchType, query);
        try (Jedis jedis = pool.getResource()){
            String json = jedis.get(key);
            if (json == null){
                return Optional.empty();
            }
            List<CachedSearchResult> cached = mapper.readValue(json, new TypeReference<>() {});
            List<SearchResult> results = cached.stream()
                    .map(c -> new SearchResult(new Chunk(c.text(), new double[0]), c.similarity()))
                    .toList();
            return Optional.of(results);
        }catch (Exception e){
            System.err.println("Error while retrieving cached results: " + e.getMessage());
            return Optional.empty();
        }
    }

    public void cacheResults(String searchType, String query, List<SearchResult> results){
        String key = buildResultCacheKey(searchType, query);
        try (Jedis jedis = pool.getResource()){
            List<CachedSearchResult> dto = results.stream()
                    .map(r -> new CachedSearchResult(r.getChunk().getText(), r.getSimilarity()))
                    .toList();
            String json = mapper.writeValueAsString(dto);
            jedis.setex(key, ttlSeconds, json);
        }catch (Exception e){
            System.err.println("Error while caching results: " + e.getMessage());
        }
    }

    private String buildResultCacheKey(String searchType, String query){
        return "cache: " + normalize(searchType) + ":" + normalize(query);
    }

    private String normalize(String input){
        return input.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public void close() {
        pool.close();
    }
}
