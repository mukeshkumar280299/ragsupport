package com.learning.ragsupport.services;

import org.apache.tomcat.util.http.fileupload.InvalidFileNameException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

@Service
public class LocalStorageService {

    private static final byte[] PDF_MAGIC = {'%', 'P', 'D', 'F', '-'};

    private final Path root;

    public LocalStorageService(@Value("${app.storage.dir: uploads}") String dir) throws IOException {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    public StoredFile save(MultipartFile file) throws IOException {
        String originalName = validate(file);

        String documentId = UUID.randomUUID().toString();
        Path target = root.resolve(documentId + ".pdf").normalize();
        if (!target.startsWith(root)) {
            throw new InvalidFileException("Invalid storage path.");
        }

        MessageDigest digest = newSha256();
        try (InputStream in = new DigestInputStream(file.getInputStream(), digest)) {
            Files.copy(in, target);                 // streams, never loads the whole file
        } catch (IOException e) {
            Files.deleteIfExists(target);           // no partial files left behind
            throw e;
        }

        return new StoredFile(documentId, originalName, target, file.getSize(),
                HexFormat.of().formatHex(digest.digest()));
    }

    /** Returns the cleaned original filename if the upload passes all checks. */
    private String validate(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("No file uploaded.");
        }

        String name = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), ""));
        if (!name.toLowerCase().endsWith(".pdf")) {
            throw new InvalidFileException("Only .pdf files are accepted.");
        }

        String type = file.getContentType();
        if (type != null && !type.equalsIgnoreCase("application/pdf")
                && !type.equalsIgnoreCase("application/octet-stream")) {
            throw new InvalidFileException("Unexpected content type: " + type);
        }

        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(PDF_MAGIC.length);
            if (!Arrays.equals(header, PDF_MAGIC)) {
                throw new InvalidFileNameException("File_Content","File content is not a PDF.");
            }
        }
        return name;
    }

    private MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public record StoredFile(String documentId, String originalName, Path path, long size, String sha256) {}

    public static class InvalidFileException extends RuntimeException {
        public InvalidFileException(String message) {
            super(message);
        }
    }

}
