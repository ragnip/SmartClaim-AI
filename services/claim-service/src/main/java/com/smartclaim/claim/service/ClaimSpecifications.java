package com.smartclaim.claim.service;

import com.smartclaim.claim.entity.Claim;
import com.smartclaim.claim.entity.ClaimStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

/** Dynamic filter building for GET /api/claims - lets ClaimController compose only the filters actually supplied. */
final class ClaimSpecifications {

    private ClaimSpecifications() {
    }

    static Specification<Claim> hasStatus(ClaimStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    static Specification<Claim> hasCategory(UUID categoryId) {
        return (root, query, cb) -> categoryId == null ? null : cb.equal(root.get("category").get("id"), categoryId);
    }

    static Specification<Claim> assignedTo(UUID analystId) {
        return (root, query, cb) -> analystId == null ? null : cb.equal(root.get("assignedAnalystId"), analystId);
    }
}
