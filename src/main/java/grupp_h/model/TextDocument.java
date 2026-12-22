package grupp_h.model;

import java.time.Instant;

// Ett inläst dokument med text och metadata. Skapas av DocumentReader och sparas av DocumentRepository.
public record TextDocument(
        String fileName,     // "horror.txt"
        String path,         // hela sökvägen till filen
        String fileType,     // "txt" eller "md"
        String content,      // texten i filen
        String contentHash,  // SHA-256 av innehållet
        Instant importedAt   // när den importerades
) {}
