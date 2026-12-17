package grupp_h.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import redis.clients.jedis.JedisPool;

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
}
