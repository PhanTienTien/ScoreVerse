package com.scoreverse.subscription.infrastructure;

import com.scoreverse.subscription.domain.WishlistItemEntity;
import com.scoreverse.subscription.domain.WishlistItemId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WishlistRepository extends JpaRepository<WishlistItemEntity, WishlistItemId> {

    List<WishlistItemEntity> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
