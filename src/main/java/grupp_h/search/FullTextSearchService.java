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

// Fulltextsökning (kommandot "search"): hittar dokument som innehåller sökorden.
// Skillnad mot vektorsökning: den här letar efter orden, inte efter betydelsen.
public class FullTextSearchService {

    private final MongoCollection<Document> collection;

    // Skapar ett textindex på "content" i documents, så att MongoDB kan söka på ord.
    // Finns indexet redan händer ingenting.
    public FullTextSearchService(MongodbConnection connection) {
        this.collection = connection.getDatabase().getCollection("documents");
        collection.createIndex(Indexes.text("content"));
    }

    // Söker på ett eller flera ord. Returnerar de 5 bästa träffarna, sorterade på MongoDB:s poäng.
    public List<FullTextResult> search(String query) {
        List<FullTextResult> results = new ArrayList<>();

        FindIterable<Document> hits = collection.find(Filters.text(query))
                .projection(Projections.metaTextScore("score"))
                .sort(Sorts.metaTextScore("score"))
                .limit(5);

        for (Document doc : hits) {
            String fileName = doc.getString("fileName");
            String content = doc.getString("content");
            double score = doc.getDouble("score");

            String preview = createPreview(content, query);

            results.add(new FullTextResult(fileName, preview, score));
        }
        return results;
    }

    // Plockar ut cirka 150 tecken runt det första sökordet, så man ser varför det blev en träff.
    // Hittas inte de exakta ordet (t.ex. sök "running", texten har "run")då visas början av texten.
    private String createPreview(String content, String query) {
        String lowerContent = content.toLowerCase();
        int index = -1;

        for (String word : query.toLowerCase().split(" ")) {
            index = lowerContent.indexOf(word);
            if (index != -1) {
                break;
            }
        }

        if (index == -1) {
            index = 0;
        }

        int start = Math.max(0, index - 75);
        int end = Math.min(content.length(), index + 75);

        return "..." + content.substring(start, end).replace("\n", " ") + "...";
    }
}
