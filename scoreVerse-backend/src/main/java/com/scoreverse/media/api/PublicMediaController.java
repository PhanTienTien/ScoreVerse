package com.scoreverse.media.api;

import com.scoreverse.media.application.MediaService;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/media")
public class PublicMediaController {

    private final MediaService mediaService;

    public PublicMediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @GetMapping("/{assetId}/preview")
    ResponseEntity<?> preview(
            @PathVariable UUID assetId,
            @RequestHeader(value = "Range", required = false) String rangeHeader
    ) {
        return mediaService.servePreview(assetId, rangeHeader);
    }

    @GetMapping("/{assetId}/stream")
    ResponseEntity<?> stream(
            @PathVariable UUID assetId,
            @RequestHeader(value = "Range", required = false) String rangeHeader
    ) {
        return mediaService.serveStream(assetId, rangeHeader);
    }

    @GetMapping("/{assetId}/download")
    ResponseEntity<?> download(@PathVariable UUID assetId) {
        return mediaService.serveDownload(assetId);
    }

    @GetMapping("/variant/{variantId}/download")
    ResponseEntity<?> downloadByVariant(@PathVariable UUID variantId) {
        return mediaService.serveDownloadByVariant(variantId);
    }
}
