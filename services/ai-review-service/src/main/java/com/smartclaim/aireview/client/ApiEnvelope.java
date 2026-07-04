package com.smartclaim.aireview.client;

/** Mirrors common-web's ApiResponse envelope shape; kept local (consumer-defined) rather than a shared client library. */
public record ApiEnvelope<T>(boolean success, T data) {
}
