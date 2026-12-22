package grupp_h.search.importer;

import grupp_h.importer.DocumentReader;
import grupp_h.model.TextDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DocumentReaderTest {

    @TempDir
    Path tempDir;

    private final DocumentReader reader = new DocumentReader();

    @Test
    void readsTxtFile() throws IOException {
        Path file = Files.writeString(tempDir.resolve("a.txt"), "Java is fun.");

        TextDocument doc = reader.read(file);

        assertEquals("a.txt", doc.fileName());
        assertEquals("txt", doc.fileType());
        assertEquals("Java is fun.", doc.content());
        assertEquals(file.toAbsolutePath().toString(), doc.path());
        assertNotNull(doc.importedAt());
    }

    @Test
    void readsMarkdownFile() throws IOException {
        Path file = Files.writeString(tempDir.resolve("notes.md"), "# Rubrik\nText här.");

        TextDocument doc = reader.read(file);

        assertEquals("md", doc.fileType());
        assertEquals("# Rubrik\nText här.", doc.content());
    }

    @Test
    void fileTypeIsCaseInsensitive() throws IOException {
        Path file = Files.writeString(tempDir.resolve("UPPER.TXT"), "innehåll");

        assertEquals("txt", reader.read(file).fileType());
    }

    @Test
    void rejectsUnsupportedFileType() throws IOException {
        Path file = Files.writeString(tempDir.resolve("doc.pdf"), "något");

        assertThrows(IOException.class, () -> reader.read(file));
    }

    @Test
    void rejectsEmptyOrBlankFile() throws IOException {
        Path file = Files.writeString(tempDir.resolve("tom.txt"), "   \n\t ");

        assertThrows(IOException.class, () -> reader.read(file));
    }

    @Test
    void rejectsDirectoryPassedToRead() {
        assertThrows(IOException.class, () -> reader.read(tempDir));
    }

    @Test
    void readAllOnSingleFileReturnsThatFile() throws IOException {
        Path file = Files.writeString(tempDir.resolve("a.txt"), "hej");

        List<TextDocument> docs = reader.readAll(file);

        assertEquals(1, docs.size());
        assertEquals("a.txt", docs.get(0).fileName());
    }

    @Test
    void readAllOnDirectorySkipsBadFilesAndKeepsGoodOnes() throws IOException {
        Files.writeString(tempDir.resolve("a.txt"), "första");
        Files.writeString(tempDir.resolve("b.md"), "andra");
        Files.writeString(tempDir.resolve("c.pdf"), "ska hoppas över");
        Files.writeString(tempDir.resolve("d.txt"), "   ");

        List<TextDocument> docs = reader.readAll(tempDir);

        assertEquals(2, docs.size());
        assertEquals("a.txt", docs.get(0).fileName());
        assertEquals("b.md", docs.get(1).fileName());
    }

    @Test
    void readAllOnMissingPathThrows() {
        Path missing = tempDir.resolve("finns-inte");

        assertThrows(IOException.class, () -> reader.readAll(missing));
    }

    @Test
    void sameContentGivesSameHash() throws IOException {
        Path first = Files.writeString(tempDir.resolve("one.txt"), "samma text");
        Path second = Files.writeString(tempDir.resolve("two.txt"), "samma text");

        assertEquals(reader.read(first).contentHash(), reader.read(second).contentHash());
    }

    @Test
    void differentContentGivesDifferentHash() throws IOException {
        Path first = Files.writeString(tempDir.resolve("one.txt"), "text ett");
        Path second = Files.writeString(tempDir.resolve("two.txt"), "text två");

        assertNotEquals(reader.read(first).contentHash(), reader.read(second).contentHash());
    }

    @Test
    void hashIsSha256OfUtf8Bytes() throws Exception {
        String text = "Åäö och möten";
        Path file = Files.writeString(tempDir.resolve("svenska.txt"), text, StandardCharsets.UTF_8);

        String expected = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));

        assertEquals(expected, reader.read(file).contentHash());
    }
}