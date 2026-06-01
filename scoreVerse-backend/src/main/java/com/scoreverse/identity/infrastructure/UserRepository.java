package com.scoreverse.identity.infrastructure;

import com.scoreverse.identity.domain.UserEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    Page<UserEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<UserEntity> findByEmailContainingIgnoreCaseOrderByCreatedAtDesc(String email, Pageable pageable);
}
