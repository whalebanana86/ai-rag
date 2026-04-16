package org.example.portfolioairag.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.Assert;
import org.springframework.web.client.RestClient;

@Configuration
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "live")
// AI provider별 인증 헤더 차이를 한 곳에 모은다.
// 서비스 계층은 provider 종류를 몰라도 되게 하고, HTTP 클라이언트 설정만 이 계층에 둔다.
public class AiClientConfig {

  @Bean
  RestClient.Builder restClientBuilder() {
    return RestClient.builder();
  }

  @Bean
  RestClient aiRestClient(RestClient.Builder builder, RagProviderProperties properties) {
    String apiKey = properties.getAi().getApiKey();
    Assert.hasText(apiKey, "AI provider API key must be configured when app.rag.provider.mode=live");

    RestClient.Builder configuredBuilder = builder
        .baseUrl(properties.getAi().getBaseUrl())
        .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);

    if ("gemini".equalsIgnoreCase(properties.getAi().getProvider())) {
      // Gemini는 Bearer가 아니라 x-goog-api-key 헤더를 사용한다.
      configuredBuilder.defaultHeader("x-goog-api-key", apiKey);
    } else {
      configuredBuilder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey);
    }

    return configuredBuilder.build();
  }
}
