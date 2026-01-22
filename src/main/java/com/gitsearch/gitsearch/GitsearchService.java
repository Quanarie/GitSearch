package com.gitsearch.gitsearch;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
class GitsearchService {

  private final GitsearchClient gitsearchClient;

  GitsearchService(GitsearchClient gitsearchClient) {
    this.gitsearchClient = gitsearchClient;
  }

  List<RepositoryResponse> getUserRepositories(String username) throws NotFoundException {
    return gitsearchClient.getUserRepositories(username).stream()
            .filter(repo -> !repo.fork())
            .parallel()
            .map(repo -> {
              List<GithubBranch> branches = gitsearchClient.getRepositoryBranches(repo.owner().login(), repo.name());
              return new RepositoryResponse(
                      repo.name(),
                      repo.owner().login(),
                      branches.stream()
                              .map(branch -> new BranchResponse(branch.name(), branch.commit().sha()))
                              .toList());
            })
            .toList();
  }
}
