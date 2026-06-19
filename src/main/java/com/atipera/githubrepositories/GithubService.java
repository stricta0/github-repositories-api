package com.atipera.githubrepositories;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
class GithubService {

    private final GithubClient githubClient;

    GithubService(GithubClient githubClient) {
        this.githubClient = githubClient;
    }

    List<RepositoryResponse> getNonForkRepositories(String username) {
        return githubClient.fetchRepositories(username).stream()
                .filter(repository -> !repository.fork())
                .map(this::toRepositoryResponse)
                .toList();
    }

    private RepositoryResponse toRepositoryResponse(GithubRepositoryDto repository) {
        List<BranchResponse> branches =
                githubClient.fetchBranches(repository.owner().login(), repository.name()).stream()
                        .map(branch -> new BranchResponse(branch.name(), branch.commit().sha()))
                        .toList();
        return new RepositoryResponse(repository.name(), repository.owner().login(), branches);
    }
}
