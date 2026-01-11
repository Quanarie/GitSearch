package com.gitsearch.gitsearch;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GitsearchIntegrationTest {

    private static final int WIREMOCK_PORT = 8090;
    private static final String USERNAME = "octocat";

    private WireMockServer wireMockServer;
    @Autowired
    private GitsearchService gitsearchService;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("gitsearch.api.base-url", () -> String.format("http://localhost:%d", WIREMOCK_PORT));
    }

    @BeforeEach
    void setup() {
        wireMockServer = new WireMockServer(WIREMOCK_PORT);
        wireMockServer.start();
        configureFor("localhost", WIREMOCK_PORT);
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void shouldReturnRepositoriesWithBranchesForValidUser() {
        // --- GIVEN ---
        stubFor(get(urlPathEqualTo("/users/" + USERNAME + "/repos"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                                [
                                    {"name": "Hello-World", "owner": {"login": "octocat"}, "fork": false},
                                    {"name": "Forked-Repo", "owner": {"login": "octocat"}, "fork": true}
                                ]
                                """)));

        stubFor(get(urlPathEqualTo("/repos/" + USERNAME + "/Hello-World/branches"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                                [
                                    {"name": "main", "commit": {"sha": "12345sha"}}
                                ]
                                """)));

        // --- WHEN ---
        List<RepositoryResponse> response = gitsearchService.getUserRepositories(USERNAME);

        // --- THEN ---
        assertThat(response).isNotNull().hasSize(1);
        RepositoryResponse actualRepo = response.get(0);
        assertThat(actualRepo.repositoryName()).isEqualTo("Hello-World");
        assertThat(actualRepo.ownerLogin()).isEqualTo("octocat");
        assertThat(actualRepo.branches())
                .hasSize(1)
                .first()
                .satisfies(branch -> {
                    assertThat(branch.name()).isEqualTo("main");
                    assertThat(branch.lastCommitSha()).isEqualTo("12345sha");
                });
        assertThat(response)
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
        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> gitsearchService.getUserRepositories(USERNAME));
        assertThat(ex.status()).isEqualTo(404);
        assertThat(ex.message()).isNotBlank();
    }
}