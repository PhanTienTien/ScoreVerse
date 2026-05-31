package com.scoreverse.subscription.infrastructure;

import com.scoreverse.subscription.domain.SubscriptionPlanEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlanEntity, UUID> {

    List<SubscriptionPlanEntity> findByActiveTrueOrderByPriceAmountAsc();

    Optional<SubscriptionPlanEntity> findByCode(String code);
}
