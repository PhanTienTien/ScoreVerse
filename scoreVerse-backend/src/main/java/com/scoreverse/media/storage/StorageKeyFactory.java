package com.scoreverse.media.storage;

import com.scoreverse.catalog.domain.MediaType;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class StorageKeyFactory {

    public String buildOriginalKey(UUID productId, UUID variantId, String extension) {
        return "products/%s/variants/%s/%s%s".formatted(
                productId,
                variantId,
                UUID.randomUUID(),
                extension.startsWith(".") ? extension : "." + extension
        );
    }

    public String buildPreviewPageKey(UUID productId, UUID variantId, UUID sourceAssetId, int pageIndex) {
        return "products/%s/variants/%s/previews/%s-page-%d.png".formatted(
                productId,
                variantId,
                sourceAssetId,
                pageIndex
        );
    }

    public static String extensionFor(MediaType mediaType, String originalFilename) {
        if (originalFilename != null && originalFilename.contains(".")) {
            return originalFilename.substring(originalFilename.lastIndexOf('.'));
        }
        return switch (mediaType) {
            case PDF_ORIGINAL -> ".pdf";
            case AUDIO_PREVIEW, AUDIO_FULL -> ".mp3";
            case THUMBNAIL, IMAGE_PREVIEW, PDF_PREVIEW_PAGE -> ".png";
            default -> ".bin";
        };
    }
}
