package com.atipera.githubrepositories;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
class GithubClient {

    private final RestClient restClient;

    GithubClient(@Value("${github.base-url}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .defaultHeader(HttpHeaders.USER_AGENT, "github-repositories-api")
                .build();
    }

    List<GithubRepositoryDto> fetchRepositories(String username) {
        return restClient.get()
                .uri("/users/{username}/repos", username)
                .retrieve()
                .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(),
                        (request, response) -> {
                            throw new UserNotFoundException(
                                    "GitHub user '%s' was not found".formatted(username));
                        })
                .body(new ParameterizedTypeReference<>() {
                });
    }

    List<GithubBranchDto> fetchBranches(String owner, String repository) {
        return restClient.get()
                .uri("/repos/{owner}/{repository}/branches", owner, repository)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }
}
