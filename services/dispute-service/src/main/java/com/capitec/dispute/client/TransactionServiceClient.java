package com.capitec.dispute.client;

import com.capitec.dispute.dto.TransactionDetailsResponse;
import com.capitec.dispute.exception.DownstreamServiceUnavailableException;
import com.capitec.dispute.exception.ResourceNotFoundException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionServiceClient {

    private final RestClient transactionServiceRestClient;

    @Retry(name = "transactionService")
    @CircuitBreaker(name = "transactionService", fallbackMethod = "getTransactionFallback")
    public TransactionDetailsResponse getTransaction(UUID transactionId, String bearerToken) {
        return transactionServiceRestClient.get()
                .uri("/api/v1/transactions/{transactionId}", transactionId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                .retrieve()
                .onStatus(status -> status.value() == 404, (request, response) -> {
                    throw new ResourceNotFoundException("Transaction not found: " + transactionId);
                })
                .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                    throw new ResourceNotFoundException("Transaction inaccessible: " + transactionId);
                })
                .body(TransactionDetailsResponse.class);
    }

    @SuppressWarnings("unused")
    private TransactionDetailsResponse getTransactionFallback(
            UUID transactionId,
            String bearerToken,
            Throwable throwable) {
        // Propagate 404 business errors directly without masking them as 503
        if (throwable instanceof ResourceNotFoundException notFound) {
            throw notFound;
        }

        log.error("Circuit breaker fallback triggered while verifying transaction {}: {}",
                transactionId, throwable.getMessage());

        throw new DownstreamServiceUnavailableException(
                "Transaction verification service is temporarily unavailable. Please try again shortly.",
                throwable
        );
    }
}
