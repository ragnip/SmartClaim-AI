package com.smartclaim.common.security;

/** The four roles used for access control across every service (see docs/db-schema.md -> roles table). */
public enum Role {
    CUSTOMER,
    CLAIMS_ANALYST,
    MANAGER,
    ADMIN
}
