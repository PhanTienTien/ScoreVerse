package com.scoreverse.media.application;

import com.scoreverse.media.storage.ObjectStorage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class MediaContentDelivery {

    private final ObjectStorage objectStorage;

    public MediaContentDelivery(ObjectStorage objectStorage) {
        this.objectStorage = objectStorage;
    }

    public ResponseEntity<? extends Resource> deliver(
            String storageKey, String contentType, String rangeHeader, boolean allowRange) {

        if (!objectStorage.exists(storageKey)) {
            return ResponseEntity.notFound().build();
        }
        Path path = objectStorage.resolvePath(storageKey);
        long contentLength;
        try {
            contentLength = Files.size(path);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }

        MediaType mediaType = MediaType.parseMediaType(contentType);

        // Full file response (no Range request)
        if (!allowRange || rangeHeader == null || rangeHeader.isBlank()) {
            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .contentLength(contentLength)
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .body(new FileSystemResource(path));
        }

        // Range request — read the requested slice into a ByteArrayResource.
        // Using ResourceRegion with ResponseEntity<?> causes a type-erasure
        // bug in Spring 6 where the generic wildcard is resolved as Object,
        // making ResourceRegionHttpMessageConverter fail its isAssignableFrom
        // check. ByteArrayResource + ResourceHttpMessageConverter has no such issue.
        HttpRange range = HttpRange.parseRanges(rangeHeader).getFirst();
        long start       = range.getRangeStart(contentLength);
        long end         = range.getRangeEnd(contentLength);
        long rangeLength = end - start + 1;

        byte[] rangeBytes;
        try (InputStream stream = Files.newInputStream(path)) {
            stream.skipNBytes(start);
            rangeBytes = stream.readNBytes((int) rangeLength);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }

        return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                .contentType(mediaType)
                .contentLength(rangeBytes.length)
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header(HttpHeaders.CONTENT_RANGE,
                        "bytes " + start + "-" + end + "/" + contentLength)
                .body(new ByteArrayResource(rangeBytes));
    }

    public static String contentTypeForStorageKey(String storageKey) {
        String lower = storageKey.toLowerCase();
        if (lower.endsWith(".pdf"))              return "application/pdf";
        if (lower.endsWith(".mp3"))              return "audio/mpeg";
        if (lower.endsWith(".png"))              return "image/png";
        if (lower.endsWith(".jpg")
                || lower.endsWith(".jpeg"))      return "image/jpeg";
        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }
}
