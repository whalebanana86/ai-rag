package org.example.portfolioairag.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rag")
// 설정값을 코드 곳곳에서 문자열로 읽지 않도록 한 곳에 모은다.
// provider 교체 시 수정 범위를 줄이기 위해 AI 관련 기본값도 여기서 관리한다.
public class RagProviderProperties {

  private String providerMode = "stub";
  private final Ai ai = new Ai();

  public String getProviderMode() {
    return providerMode;
  }

  public void setProviderMode(String providerMode) {
    this.providerMode = providerMode;
  }

  public Ai getAi() {
    return ai;
  }

  public static class Ai {

    // 기본 provider를 gemini로 둔 것은 현재 운영 경로의 주 사용처가 Gemini이기 때문이다.
    private String provider = "gemini";
    private String apiKey;
    private String baseUrl = "https://generativelanguage.googleapis.com/v1beta";
    private String embeddingModel = "gemini-embedding-001";
    private int embeddingDimensions = 1536;
    private String responseModel = "gemini-2.5-flash";

    public String getProvider() {
      return provider;
    }

    public void setProvider(String provider) {
      this.provider = provider;
    }

    public String getApiKey() {
      return apiKey;
    }

    public void setApiKey(String apiKey) {
      this.apiKey = apiKey;
    }

    public String getBaseUrl() {
      return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
    }

    public String getEmbeddingModel() {
      return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
      this.embeddingModel = embeddingModel;
    }

    public int getEmbeddingDimensions() {
      return embeddingDimensions;
    }

    public void setEmbeddingDimensions(int embeddingDimensions) {
      this.embeddingDimensions = embeddingDimensions;
    }

    public String getResponseModel() {
      return responseModel;
    }

    public void setResponseModel(String responseModel) {
      this.responseModel = responseModel;
    }
  }
}
