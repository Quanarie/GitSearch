package com.gitsearch.gitsearch;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
class GitsearchClient {

  private final RestClient restClient;

  GitsearchClient(@Value("${gitsearch.api.base-url:https://api.github.com}") String apiUrl) {
    this.restClient = RestClient.builder()
        .baseUrl(apiUrl)
        .defaultHeader("Accept", "application/json")
        .defaultHeader("User-Agent", "GitSearch-App")
        .build();
  }

  List<GithubRepo> getUserRepositories(String username) {
    return restClient.get()
        .uri("/users/{username}/repos", username)
        .retrieve()
        .body(new ParameterizedTypeReference<>() {
        });
  }

  List<GithubBranch> getRepositoryBranches(String owner, String repoName) {
    return restClient.get()
        .uri("/repos/{owner}/{repo}/branches", owner, repoName)
        .retrieve()
        .body(new ParameterizedTypeReference<>() {
        });
  }

}
