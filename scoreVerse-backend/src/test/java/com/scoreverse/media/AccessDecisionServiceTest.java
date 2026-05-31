package com.scoreverse.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.domain.ProcessingStatus;
import com.scoreverse.catalog.domain.ProductEntity;
import com.scoreverse.catalog.domain.ProductStatus;
import com.scoreverse.catalog.domain.ProductVariantEntity;
import com.scoreverse.catalog.domain.ProductVisibility;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.media.application.AccessDecisionService;
import com.scoreverse.media.application.MediaAccessAction;
import com.scoreverse.subscription.domain.EntitlementPermission;
import com.scoreverse.subscription.domain.ResourceType;
import com.scoreverse.subscription.domain.SubscriptionEntity;
import com.scoreverse.subscription.infrastructure.EntitlementRepository;
import com.scoreverse.subscription.infrastructure.SubscriptionRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccessDecisionServiceTest {

    static final UUID USER_ID = UUID.randomUUID();
    static final UUID VARIANT_ID = UUID.randomUUID();

    @Mock
    EntitlementRepository entitlementRepository;

    @Mock
    SubscriptionRepository subscriptionRepository;

    AccessDecisionService service;

    @BeforeEach
    void setUp() {
        service = new AccessDecisionService(entitlementRepository, subscriptionRepository);
    }

    // ─── VIEW_PREVIEW ────────────────────────────────────────────────────────

    @Test
    void previewPage_publishedProduct_allowed() {
        var asset = buildAsset(MediaType.PDF_PREVIEW_PAGE, true, true);
        assertThat(service.isAllowed(MediaAccessAction.VIEW_PREVIEW, asset, null, null)).isTrue();
    }

    @Test
    void audioPreview_publishedProduct_allowed() {
        var asset = buildAsset(MediaType.AUDIO_PREVIEW, true, true);
        assertThat(service.isAllowed(MediaAccessAction.VIEW_PREVIEW, asset, USER_ID, UserRole.CUSTOMER)).isTrue();
    }

    @Test
    void thumbnail_publishedProduct_allowed() {
        var asset = buildAsset(MediaType.THUMBNAIL, true, true);
        assertThat(service.isAllowed(MediaAccessAction.VIEW_PREVIEW, asset, null, null)).isTrue();
    }

    @Test
    void imagePreview_publishedProduct_allowed() {
        var asset = buildAsset(MediaType.IMAGE_PREVIEW, true, true);
        assertThat(service.isAllowed(MediaAccessAction.VIEW_PREVIEW, asset, USER_ID, UserRole.CUSTOMER)).isTrue();
    }

    @Test
    void audioFull_viewPreview_denied() {
        var asset = buildAsset(MediaType.AUDIO_FULL, true, true);
        assertThat(service.isAllowed(MediaAccessAction.VIEW_PREVIEW, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void pdfOriginal_viewPreview_denied() {
        var asset = buildAsset(MediaType.PDF_ORIGINAL, true, true);
        assertThat(service.isAllowed(MediaAccessAction.VIEW_PREVIEW, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void previewPage_unpublishedProduct_customer_denied() {
        var asset = buildAsset(MediaType.PDF_PREVIEW_PAGE, false, true);
        assertThat(service.isAllowed(MediaAccessAction.VIEW_PREVIEW, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void previewPage_unpublishedProduct_admin_allowed() {
        var asset = buildAsset(MediaType.PDF_PREVIEW_PAGE, false, true);
        assertThat(service.isAllowed(MediaAccessAction.VIEW_PREVIEW, asset, USER_ID, UserRole.ADMIN)).isTrue();
    }

    // ─── STREAM_FULL_AUDIO ────────────────────────────────────────────────────

    @Test
    void streamFullAudio_admin_alwaysAllowed() {
        var asset = buildAsset(MediaType.AUDIO_FULL, true, true);
        assertThat(service.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, USER_ID, UserRole.ADMIN)).isTrue();
    }

    @Test
    void streamFullAudio_guest_denied() {
        var asset = buildAsset(MediaType.AUDIO_FULL, true, true);
        assertThat(service.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, null, null)).isFalse();
    }

    @Test
    void streamFullAudio_wrongMediaType_denied() {
        var asset = buildAsset(MediaType.AUDIO_PREVIEW, true, true);
        assertThat(service.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void streamFullAudio_ownedVariant_allowed() {
        var asset = buildAsset(MediaType.AUDIO_FULL, true, true);
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_AUDIO_PRODUCT, ResourceType.VARIANT, VARIANT_ID))
                .thenReturn(true);

        assertThat(service.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, USER_ID, UserRole.CUSTOMER)).isTrue();
    }

    @Test
    void streamFullAudio_proSubscriptionActive_allowed() {
        var asset = buildAsset(MediaType.AUDIO_FULL, true, true);
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_AUDIO_PRODUCT, ResourceType.VARIANT, VARIANT_ID))
                .thenReturn(false);
        when(subscriptionRepository.findEffectiveSubscription(eq(USER_ID), any(Instant.class), any()))
                .thenReturn(Optional.of(mock(SubscriptionEntity.class)));

        assertThat(service.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, USER_ID, UserRole.CUSTOMER)).isTrue();
    }

    @Test
    void streamFullAudio_proSubscriptionCancelled_stillAllowedInPeriod() {
        // findEffectiveSubscription includes CANCELLED in its query — returning non-empty means still within period
        var asset = buildAsset(MediaType.AUDIO_FULL, true, true);
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_AUDIO_PRODUCT, ResourceType.VARIANT, VARIANT_ID))
                .thenReturn(false);
        when(subscriptionRepository.findEffectiveSubscription(eq(USER_ID), any(Instant.class), any()))
                .thenReturn(Optional.of(mock(SubscriptionEntity.class)));

        assertThat(service.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, USER_ID, UserRole.CUSTOMER)).isTrue();
    }

    @Test
    void streamFullAudio_catalogEntitlementFromAdmin_allowed() {
        var asset = buildAsset(MediaType.AUDIO_FULL, true, true);
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_AUDIO_PRODUCT, ResourceType.VARIANT, VARIANT_ID))
                .thenReturn(false);
        when(subscriptionRepository.findEffectiveSubscription(eq(USER_ID), any(Instant.class), any()))
                .thenReturn(Optional.empty());
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_AUDIO_CATALOG, ResourceType.CATALOG, null))
                .thenReturn(true);

        assertThat(service.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, USER_ID, UserRole.CUSTOMER)).isTrue();
    }

    @Test
    void streamFullAudio_noOwnershipNoProNoEntitlement_denied() {
        var asset = buildAsset(MediaType.AUDIO_FULL, true, true);
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_AUDIO_PRODUCT, ResourceType.VARIANT, VARIANT_ID))
                .thenReturn(false);
        when(subscriptionRepository.findEffectiveSubscription(eq(USER_ID), any(Instant.class), any()))
                .thenReturn(Optional.empty());
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_AUDIO_CATALOG, ResourceType.CATALOG, null))
                .thenReturn(false);

        assertThat(service.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void streamFullAudio_unpublishedProduct_customer_denied() {
        var asset = buildAsset(MediaType.AUDIO_FULL, false, true);
        assertThat(service.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void streamFullAudio_hiddenProduct_customer_denied() {
        var asset = buildAsset(MediaType.AUDIO_FULL, true, false);
        assertThat(service.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    // ─── DOWNLOAD_FULL_PDF ────────────────────────────────────────────────────

    @Test
    void downloadFullPdf_admin_alwaysAllowed() {
        var asset = buildAsset(MediaType.PDF_ORIGINAL, true, true);
        assertThat(service.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, USER_ID, UserRole.ADMIN)).isTrue();
    }

    @Test
    void downloadFullPdf_guest_denied() {
        var asset = buildAsset(MediaType.PDF_ORIGINAL, true, true);
        assertThat(service.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, null, null)).isFalse();
    }

    @Test
    void downloadFullPdf_wrongMediaType_denied() {
        var asset = buildAsset(MediaType.PDF_PREVIEW_PAGE, true, true);
        assertThat(service.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void downloadFullPdf_withValidEntitlement_allowed() {
        var asset = buildAsset(MediaType.PDF_ORIGINAL, true, true);
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_PDF, ResourceType.VARIANT, VARIANT_ID))
                .thenReturn(true);

        assertThat(service.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, USER_ID, UserRole.CUSTOMER)).isTrue();
    }

    @Test
    void downloadFullPdf_noEntitlement_denied() {
        var asset = buildAsset(MediaType.PDF_ORIGINAL, true, true);
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_PDF, ResourceType.VARIANT, VARIANT_ID))
                .thenReturn(false);

        assertThat(service.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void downloadFullPdf_revokedEntitlement_denied() {
        // Repository returns false when entitlement is revoked (revokedAt != null)
        var asset = buildAsset(MediaType.PDF_ORIGINAL, true, true);
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_PDF, ResourceType.VARIANT, VARIANT_ID))
                .thenReturn(false);

        assertThat(service.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void downloadFullPdf_proSubscriptionButNoEntitlement_denied() {
        // Pro subscription only grants audio streaming, NOT PDF download
        var asset = buildAsset(MediaType.PDF_ORIGINAL, true, true);
        when(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                USER_ID, EntitlementPermission.FULL_PDF, ResourceType.VARIANT, VARIANT_ID))
                .thenReturn(false);

        assertThat(service.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void downloadFullPdf_unpublishedProduct_customer_denied() {
        var asset = buildAsset(MediaType.PDF_ORIGINAL, false, true);
        assertThat(service.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, USER_ID, UserRole.CUSTOMER)).isFalse();
    }

    @Test
    void downloadFullPdf_unpublishedProduct_admin_allowed() {
        var asset = buildAsset(MediaType.PDF_ORIGINAL, false, true);
        assertThat(service.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, USER_ID, UserRole.ADMIN)).isTrue();
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private MediaAssetEntity buildAsset(MediaType mediaType, boolean published, boolean publicVisible) {
        ProductEntity product = new ProductEntity();
        product.setStatus(published ? ProductStatus.PUBLISHED : ProductStatus.DRAFT);
        product.setVisibility(publicVisible ? ProductVisibility.PUBLIC : ProductVisibility.HIDDEN);

        ProductVariantEntity variant = new ProductVariantEntity();
        variant.setId(VARIANT_ID);
        variant.setProduct(product);

        MediaAssetEntity asset = new MediaAssetEntity();
        asset.setId(UUID.randomUUID());
        asset.setProduct(product);
        asset.setVariant(variant);
        asset.setMediaType(mediaType);
        asset.setStorageKey("test/key.bin");
        asset.setProcessingStatus(ProcessingStatus.READY);
        return asset;
    }
}
