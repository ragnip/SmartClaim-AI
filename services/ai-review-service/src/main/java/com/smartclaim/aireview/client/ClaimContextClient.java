package com.smartclaim.aireview.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.UUID;

@Component
public class ClaimContextClient {

    private final WebClient webClient;
    private final ServiceTokenProvider tokenProvider;

    public ClaimContextClient(@Qualifier("loadBalancedWebClientBuilder") WebClient.Builder builder,
                               ServiceTokenProvider tokenProvider) {
        this.webClient = builder.build();
        this.tokenProvider = tokenProvider;
    }

    public ClaimContext fetchClaim(UUID claimId) {
        ApiEnvelope<ClaimDetailDto> response = webClient.get()
                .uri("http://claim-service/api/claims/{id}", claimId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProvider.mintServiceToken())
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiEnvelope<ClaimDetailDto>>() {
                })
                .block();

        if (response == null || !response.success() || response.data() == null || response.data().claim() == null) {
            throw new IllegalStateException("claim-service returned no data for claim " + claimId);
        }

        ClaimDto claim = response.data().claim();
        return new ClaimContext(claim.description(), claim.categoryName(), claim.claimAmount(), claim.requiredDocuments());
    }
}
