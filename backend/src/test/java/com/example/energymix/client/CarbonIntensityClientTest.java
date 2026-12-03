package com.example.energymix.client;

import com.example.energymix.client.dto.CarbonIntensityApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CarbonIntensityClientTest {
    @Test
    void leavesTimestampColonsUnencodedInTheRequestPath() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CarbonIntensityClient client = new CarbonIntensityClient(builder, "https://api.carbonintensity.org.uk/");

        server.expect(requestTo(
                        "https://api.carbonintensity.org.uk/generation/2027-01-01T10:00Z/2027-01-01T11:00Z"
                ))
                .andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));

        CarbonIntensityApiResponse response = client.call(
                OffsetDateTime.parse("2027-01-01T10:00:00Z"),
                OffsetDateTime.parse("2027-01-01T11:00:00Z")
        );

        assertThat(response.data()).isEmpty();
        server.verify();
    }
}
