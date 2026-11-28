package com.spendwise.report.client;

import com.spendwise.report.dto.ForecastDto.ForecastRequest;
import com.spendwise.report.dto.ForecastDto.ForecastResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PredictionClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public PredictionClient(
            RestClient.Builder builder,
            ObjectMapper objectMapper,
            @Value("${prediction.service.url}") String serviceUrl) {
        this.restClient = builder.baseUrl(serviceUrl).build();
        this.objectMapper = objectMapper;
    }

    public ForecastResponse forecast(ForecastRequest request) {
        try {
            ForecastResponse response = restClient.post()
                .uri("/forecast")
                .body(request)
                .retrieve()
                .body(ForecastResponse.class);
            if (response == null) {
                throw new IllegalStateException("Prediction service returned an empty forecast.");
            }
            return response;
        } catch (RestClientResponseException error) {
            throw new ResponseStatusException(
                error.getStatusCode(),
                getErrorMessage(error),
                error
            );
        } catch (ResourceAccessException error) {
            throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Prediction service is unavailable.",
                error
            );
        }
    }

    private String getErrorMessage(RestClientResponseException error) {
        String responseBody = error.getResponseBodyAsString();
        try {
            JsonNode body = objectMapper.readTree(responseBody);
            JsonNode detail = body == null ? null : body.get("detail");
            if (detail != null && detail.isTextual()) {
                return detail.asText();
            }
        } catch (JsonProcessingException parseError) {
            return "Prediction service returned HTTP " + error.getStatusCode().value()
                + " with an unreadable error response.";
        }
        return "Prediction service returned HTTP " + error.getStatusCode().value() + ".";
    }
}
