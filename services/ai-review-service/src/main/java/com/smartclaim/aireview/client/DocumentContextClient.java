package com.smartclaim.aireview.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.UUID;

@Component
public class DocumentContextClient {

    private final WebClient webClient;
    private final ServiceTokenProvider tokenProvider;

    public DocumentContextClient(@Qualifier("loadBalancedWebClientBuilder") WebClient.Builder builder,
                                  ServiceTokenProvider tokenProvider) {
        this.webClient = builder.build();
        this.tokenProvider = tokenProvider;
    }

    public List<String> fetchUploadedDocumentTypes(UUID claimId) {
        ApiEnvelope<List<DocumentDto>> response = webClient.get()
                .uri("http://document-service/api/documents/claims/{claimId}", claimId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProvider.mintServiceToken())
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiEnvelope<List<DocumentDto>>>() {
                })
                .block();

        if (response == null || response.data() == null) {
            return List.of();
        }
        return response.data().stream().map(DocumentDto::documentType).toList();
    }
}
