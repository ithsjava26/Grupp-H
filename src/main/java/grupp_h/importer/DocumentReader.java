package grupp_h.importer;

import grupp_h.model.TextDocument;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;

// Läser .txt- och .md-filer från disken och gör om dem till TextDocument.
public class DocumentReader {

    // Läser en fil. Kastar IOException om filen saknas, har fel filtyp eller är tom.
    public TextDocument read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException(file + " is not a regular file");
        }

        String fileName = file.getFileName().toString();
        String fileType = getFileType(fileName);
        if (!fileType.equals("txt") && !fileType.equals("md")) {
            throw new IOException(fileName + " is not a supported filetype");
        }

        String content = Files.readString(file);
        if (content.isBlank()) {
            throw new IOException(fileName + " is empty");
        }

        return new TextDocument(
                fileName, file.toAbsolutePath().toString(), fileType, content, createContentHash(content), Instant.now()
        );
    }

    // Används av "import": läser en enskild fil, eller alla filer i en mapp.
    // Filer i mappen som inte går att läsa hoppas över, resten importeras ändå.
    public List<TextDocument> readAll(Path path) throws IOException {
        if (Files.isRegularFile(path)) {
            return List.of(read(path));
        }
        if (!Files.isDirectory(path)) {
            throw new IOException(path + " does not exist");
        }

        List<TextDocument> documents = new ArrayList<>();
        try (Stream<Path> files = Files.list(path)) {
            for (Path file : files.sorted().toList()) {
                try {
                    documents.add(read(file));
                } catch (IOException e) {
                    System.out.println("Skipped: " + e.getMessage());
                }
            }
        }
        return documents;
    }

    // Plockar ut filändelsen, t.ex. "horror.txt" ger "txt".
    private String getFileType(String fileName) {
        int index = fileName.lastIndexOf('.');
        return index == -1 ? "" : fileName.substring(index + 1).toLowerCase();
    }

    // SHA-256-hash av texten. Samma text ger samma hash, så den används för att hitta dubbletter.
    private String createContentHash(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content.getBytes());
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
