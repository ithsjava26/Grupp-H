package grupp_h.search;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import grupp_h.database.MongodbConnection;
import grupp_h.model.FullTextResult;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

public class FullTextSearchService {

    private final MongoCollection<Document> collection;

    public FullTextSearchService(MongodbConnection connection) {
        this.collection = connection.getDatabase().getCollection("documents");

        // Skapar ett textindex på innehållet så att MongoDB kan söka på ord.
        collection.createIndex(Indexes.text("content"));
    }

    public List<FullTextResult> search(String query) {
        List<FullTextResult> results = new ArrayList<>();

        // Hittar dokument som innehåller orden, sorterar på poäng och tar de 5 bästa.
        FindIterable<Document> hits = collection.find(Filters.text(query))
                .projection(Projections.metaTextScore("score"))
                .sort(Sorts.metaTextScore("score"))
                .limit(5);

        // Gör om varje träff till ett FullTextResult.
        for (Document doc : hits) {
            String fileName = doc.getString("fileName");
            String content = doc.getString("content");
            double score = doc.getDouble("score");

            String preview = createPreview(content, query);

            results.add(new FullTextResult(fileName, preview, score));
        }
        return results;
    }

    private String createPreview(String content, String query) {
        String lowerContent = content.toLowerCase();
        int index = -1;

        // Letar efter det första sökordet som finns i texten.
        for (String word : query.toLowerCase().split(" ")) {
            index = lowerContent.indexOf(word);
            if (index != -1) {
                break;
            }
        }

        // Hittas inte det exakta ordet så visas början av texten. T.ex. Sök running, finns bara run.
        if (index == -1) {
            index = 0;
        }

        // Tar 75 tecken före och efter ordet, men inte utanför texten.
        int start = Math.max(0, index - 75);
        int end = Math.min(content.length(), index + 75);

        return "..." + content.substring(start, end).replace("\n", " ") + "...";
    }
}
