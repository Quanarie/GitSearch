package com.gitsearch.gitsearch;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.apache.commons.lang3.time.StopWatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class GitsearchIntegrationTest {

    private static final String USERNAME = "octocat";
    private static final String WMHOST = "localhost";
    private static final int WMPORT = 8090;

    private WireMockServer wireMockServer;

    @Autowired
    private RestTestClient restTestClient;

    @BeforeEach
    void setup() {
        wireMockServer = new WireMockServer(WMPORT);
        wireMockServer.start();
        configureFor(WMHOST, WMPORT);
    }

    @AfterEach
    void tearDown() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    void stubGetWithDelay(String url, String body) {
        stubFor(get(urlPathEqualTo(url))
                .willReturn(aResponse()
                        .withFixedDelay(1000)
                        .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                        .withBody(body)));
    }

    @Test
    void shouldReturnRepositoriesWithBranchesForValidUser() {
        // --- GIVEN ---
        stubGetWithDelay("/users/" + USERNAME + "/repos", """
                [
                    {"name": "Hello-World", "owner": {"login": "octocat"}, "fork": false},
                    {"name": "Awesome-Repo", "owner": {"login": "octocat"}, "fork": false},
                    {"name": "Forked-Repo", "owner": {"login": "octocat"}, "fork": true}
                ]""");
        stubGetWithDelay("/repos/" + USERNAME + "/Hello-World/branches", """
                [
                    {"name": "main", "commit": {"sha": "12345sha"}}
                ]
                """);
        stubGetWithDelay("/repos/" + USERNAME + "/Awesome-Repo/branches", """
                [
                    {"name": "develop", "commit": {"sha": "67890sha"}},
                    {"name": "feature/new", "commit": {"sha": "abcdefsha"}}
                ]
                """);

        // --- WHEN ---
        StopWatch stopWatch = StopWatch.createStarted();
        var response = restTestClient.get()
                .uri("/api/repos/" + USERNAME)
                .exchange()
                .expectStatus().isOk()
                .expectBody(new org.springframework.core.ParameterizedTypeReference<List<RepositoryResponse>>() {
                })
                .returnResult();
        stopWatch.stop();

        // --- THEN ---
        final List<RepositoryResponse> body = response.getResponseBody();
        assertThat(body).isNotNull().hasSize(2);

        verify(3, getRequestedFor(urlMatching(".*")));
        assertThat(stopWatch.getTime()).isGreaterThanOrEqualTo(2000L).isLessThan(3000L);

        RepositoryResponse helloWorld = body.stream()
                .filter(r -> r.repositoryName().equals("Hello-World"))
                .findFirst()
                .orElseThrow();
        assertThat(helloWorld.ownerLogin()).isEqualTo(USERNAME);
        assertThat(helloWorld.branches()).hasSize(1);
        assertThat(helloWorld.branches().get(0).name()).isEqualTo("main");

        RepositoryResponse awesomeRepo = body.stream()
                .filter(r -> r.repositoryName().equals("Awesome-Repo"))
                .findFirst()
                .orElseThrow();
        assertThat(awesomeRepo.branches()).hasSize(2);

        assertThat(body)
                .extracting(RepositoryResponse::repositoryName)
                .doesNotContain("Forked-Repo");
    }

    @Test
    void shouldReturn404JsonWhenUserNotFound() {
        // --- GIVEN ---
        stubFor(get(urlPathEqualTo("/users/" + USERNAME + "/repos"))
                .willReturn(aResponse()
                        .withStatus(404)
                        .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                        .withBody("{\"message\": \"Not Found\"}")));

        // --- WHEN & THEN ---
        var result = restTestClient.get()
                .uri("/api/repos/" + USERNAME)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody(ErrorResponse.class)
                .returnResult();

        final ErrorResponse errorResponse = result.getResponseBody();
        assertThat(errorResponse).isNotNull();
        assertThat(errorResponse.status()).isEqualTo(404);
        assertThat(errorResponse.message()).isNotBlank();
    }

    @Test
    void shouldReturnEmptyListWhenUserHasNoRepositories() {
        // --- GIVEN ---
        stubFor(get(urlPathEqualTo("/users/" + USERNAME + "/repos"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                        .withBody("[]")));

        // --- WHEN & THEN ---
        var result = restTestClient.get()
                .uri("/api/repos/" + USERNAME)
                .exchange()
                .expectStatus().isOk()
                .expectBody(new org.springframework.core.ParameterizedTypeReference<List<RepositoryResponse>>() {
                })
                .returnResult();

        assertThat(result.getResponseBody()).isNotNull().isEmpty();
    }
}
