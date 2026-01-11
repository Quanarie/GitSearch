package com.gitsearch.gitsearch;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GitsearchIntegrationTest {

    private static final String USERNAME = "octocat";
    private static final String WMHOST = "localhost";
    private static final int WMPORT = 8090;

    private WireMockServer wireMockServer;
    @Autowired
    private GitsearchController gitsearchController;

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
        ResponseEntity<List<RepositoryResponse>> response = gitsearchController.listUserRepositories(USERNAME);

        // --- THEN ---
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull().hasSize(1);
        RepositoryResponse actualRepo = response.getBody().get(0);
        assertThat(actualRepo.repositoryName()).isEqualTo("Hello-World");
        assertThat(actualRepo.ownerLogin()).isEqualTo(USERNAME);
        assertThat(actualRepo.branches())
                .hasSize(1)
                .first()
                .satisfies(branch -> {
                    assertThat(branch.name()).isEqualTo("main");
                    assertThat(branch.lastCommitSha()).isEqualTo("12345sha");
                });
        assertThat(response.getBody())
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
        try {
            gitsearchController.listUserRepositories(USERNAME);
            throw new AssertionError("Expected NotFoundException to be thrown");
        } catch (NotFoundException ex) {
            assertThat(ex.status()).isEqualTo(404);
            assertThat(ex.message()).isNotBlank();
        }
    }
}