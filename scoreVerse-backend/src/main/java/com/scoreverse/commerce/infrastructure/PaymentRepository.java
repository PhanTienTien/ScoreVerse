package com.scoreverse.commerce.infrastructure;

import com.scoreverse.commerce.domain.PaymentEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<PaymentEntity, UUID> {

    Optional<PaymentEntity> findByGatewayTxnRef(String gatewayTxnRef);

    Optional<PaymentEntity> findFirstByOrderId(UUID orderId);
}
