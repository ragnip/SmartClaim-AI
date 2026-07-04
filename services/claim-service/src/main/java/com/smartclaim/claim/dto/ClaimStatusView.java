package com.smartclaim.claim.dto;

/** Cached (see claim-status Redis cache) so repeated status polls skip the DB entirely. */
public record ClaimStatusView(String status, String customerId) {
}
