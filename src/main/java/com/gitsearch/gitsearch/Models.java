package com.gitsearch.gitsearch;

import java.util.List;

class NotFoundException extends RuntimeException {
  private final int status;
  private final String message;

  public NotFoundException(int status, String message) {
    super(message);
    this.status = status;
    this.message = message;
  }

  public int status() {
    return status;
  }

  public String message() {
    return message;
  }
}

record ErrorResponse(int status, String message) {
}

record RepositoryResponse(String repositoryName, String ownerLogin, List<BranchResponse> branches) {
}

record BranchResponse(String name, String lastCommitSha) {
}

record GithubRepo(String name, GithubOwner owner, boolean fork) {
}

record GithubOwner(String login) {
}

record GithubBranch(String name, GithubCommit commit) {
}

record GithubCommit(String sha) {
}
