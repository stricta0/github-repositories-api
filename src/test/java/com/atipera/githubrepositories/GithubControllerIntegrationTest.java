package com.atipera.githubrepositories;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GithubControllerIntegrationTest {

    @RegisterExtension
    static WireMockExtension githubApi = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void overrideGithubBaseUrl(DynamicPropertyRegistry registry) {
        registry.add("github.base-url", githubApi::baseUrl);
    }

    @LocalServerPort
    private int port;

    private RestTestClient restTestClient;

    @BeforeEach
    void setUp() {
        restTestClient = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void returnsNonForkRepositoriesWithTheirBranches() {
        githubApi.stubFor(get(urlEqualTo("/users/octocat/repos"))
                .willReturn(okJson("""
                        [
                          {"name": "hello-world", "fork": false, "owner": {"login": "octocat"}},
                          {"name": "forked-project", "fork": true, "owner": {"login": "octocat"}}
                        ]
                        """)));
        githubApi.stubFor(get(urlEqualTo("/repos/octocat/hello-world/branches"))
                .willReturn(okJson("""
                        [
                          {"name": "main", "commit": {"sha": "f5a1b2c3"}},
                          {"name": "develop", "commit": {"sha": "9d8e7f6a"}}
                        ]
                        """)));

        restTestClient.get().uri("/users/octocat/repositories")
                .exchange()
                .expectStatus().isOk()
                .expectBody(RepositoryResponse[].class)
                .value(repositories -> {
                    assertThat(repositories).hasSize(1);
                    assertThat(repositories[0].repositoryName()).isEqualTo("hello-world");
                    assertThat(repositories[0].ownerLogin()).isEqualTo("octocat");
                    assertThat(repositories[0].branches()).containsExactly(
                            new BranchResponse("main", "f5a1b2c3"),
                            new BranchResponse("develop", "9d8e7f6a"));
                });
    }

    @Test
    void returnsNotFoundInRequiredFormatWhenUserDoesNotExist() {
        githubApi.stubFor(get(urlEqualTo("/users/ghost-user/repos"))
                .willReturn(okJson("""
                        {"message": "Not Found"}
                        """).withStatus(404)));

        restTestClient.get().uri("/users/ghost-user/repositories")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody(ErrorResponse.class)
                .value(error -> {
                    assertThat(error.status()).isEqualTo(404);
                    assertThat(error.message()).isNotBlank();
                });
    }
}
