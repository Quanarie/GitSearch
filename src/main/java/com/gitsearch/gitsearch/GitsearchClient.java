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

  List<GithubRepo> getUserRepositories(String username) throws NotFoundException {
    return get("/users/{username}/repos", new ParameterizedTypeReference<List<GithubRepo>>() {
    }, username);
  }

  List<GithubBranch> getRepositoryBranches(String owner, String repoName) throws NotFoundException {
    return get("/repos/{owner}/{repo}/branches", new ParameterizedTypeReference<List<GithubBranch>>() {
    }, owner, repoName);
  }

  private <T> T get(String uri, ParameterizedTypeReference<T> typeRef, Object... uriVars) throws NotFoundException {
    return restClient.get()
        .uri(uri, uriVars)
        .retrieve()
        .onStatus(s -> s.value() == 404, (req, res) -> {
          throw new NotFoundException(404, "Resource not found");
        })
        .body(typeRef);
  }

}
