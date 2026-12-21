package grupp_h.model;

// En träff från fulltextsökningen: vilken fil, en bit text runt sökordet och MongoDB:s poäng.
public record FullTextResult(String fileName, String preview, double score) {
}
