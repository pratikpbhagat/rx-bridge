package com.rxbridge.patient.dispensing;

import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Consumes the dispensing-system's versioned internal API contract
 * (/api/v1/orders). Deliberately data-minimized per Section 5: only what's
 * needed to fulfill and ship crosses the boundary, never the full
 * consultation answer set.
 */
@Component
public class DispensingClient {

    private final WebClient webClient;

    public DispensingClient(WebClient dispensingSystemWebClient) {
        this.webClient = dispensingSystemWebClient;
    }

    public DispensingOrderApiResponse submitOrder(ReceiveOrderApiRequest request) {
        return webClient.post()
                .uri("/api/v1/orders")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(DispensingOrderApiResponse.class)
                .block();
    }
}
