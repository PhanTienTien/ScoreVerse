package com.scoreverse.media.api;

import com.scoreverse.catalog.api.dto.MediaAssetResponse;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.media.application.MediaService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMediaController {

    private final MediaService mediaService;

    public AdminMediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @PostMapping(
            value = "/variants/{variantId}/media/upload",
            consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    MediaAssetResponse upload(
            @PathVariable UUID variantId,
            @RequestParam("mediaType") MediaType mediaType,
            @RequestParam("file") MultipartFile file
    ) {
        return mediaService.uploadVariantMedia(variantId, mediaType, file);
    }

    @DeleteMapping("/media/{assetId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteMediaAsset(@PathVariable UUID assetId) {
        mediaService.deleteMediaAsset(assetId);
    }
}
