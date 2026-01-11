package com.gitsearch.gitsearch;

import java.util.List;

record RepositoryResponse(String repositoryName, String ownerLogin, List<BranchResponse> branches) {
}

record BranchResponse(String name, String lastCommitSha) {
}

record ErrorResponse(int status, String message) {
}

record GithubRepo(String name, GithubOwner owner, boolean fork) {
}

record GithubOwner(String login) {
}

record GithubBranch(String name, GithubCommit commit) {
}

record GithubCommit(String sha) {
}
