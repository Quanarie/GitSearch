package com.gitsearch.gitsearch;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/github")
public class GitsearchController {

  private final GitsearchService githubService;

  GitsearchController(GitsearchService githubService) {
    this.githubService = githubService;
  }

  @GetMapping("/repos/{username}")
  public ResponseEntity<List<RepositoryResponse>> listUserRepositories(@PathVariable String username) {
    return ResponseEntity.ok(githubService.getUserRepositories(username));
  }
}
