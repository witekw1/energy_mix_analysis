package com.example.energymix.client;

import com.example.energymix.client.dto.CarbonIntensityApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@Component
public class CarbonIntensityClient {
    /**
     * Formatter to ensure that the datetime format is compatible with what the API expects
     */
    private static final DateTimeFormatter API_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm'Z'").withZone(ZoneOffset.UTC);

    private final RestClient restClient;
    private final String apiBaseUrl;

    /**
     * Constructor responsible for creating the RestClient and setting the baseUrl of the API
     * @param builder the builder that will create the RestClient
     * @param baseUrl the base URL of the API
     */
    public CarbonIntensityClient(
            RestClient.Builder builder,
            @Value("${generation-mix.mix-url}") String baseUrl) {
        this.apiBaseUrl = baseUrl.replaceAll("/+$", "");
        this.restClient = builder.build();
    }

    public CarbonIntensityApiResponse call(OffsetDateTime from, OffsetDateTime to) {
        URI uri = URI.create("%s/generation/%s/%s".formatted(
                apiBaseUrl,
                API_TIME.format(from),
                API_TIME.format(to)
        ));

        return restClient.get()
                .uri(uri)
                .retrieve()
                .body(CarbonIntensityApiResponse.class);
    }
}
