package grupp_h.importer;

import grupp_h.model.TextDocument;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

public class DocumentReader {
    public TextDocument read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException(file.toString() + " is not a regular file");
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

    private String getFileType(String fileName) {
        int index = fileName.lastIndexOf('.');
        return index == -1 ? "" : fileName.substring(index + 1).toLowerCase();
    }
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
