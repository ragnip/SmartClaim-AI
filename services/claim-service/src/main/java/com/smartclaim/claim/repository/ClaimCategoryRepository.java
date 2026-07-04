package com.smartclaim.claim.repository;

import com.smartclaim.claim.entity.ClaimCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ClaimCategoryRepository extends JpaRepository<ClaimCategory, UUID> {

    Optional<ClaimCategory> findByName(String name);
}
