package com.smartclaim.aireview.client;

/** Mirrors claim-service's ClaimDetailResponse - only the "claim" field is needed here. */
public record ClaimDetailDto(ClaimDto claim) {
}
