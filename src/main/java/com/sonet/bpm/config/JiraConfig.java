package com.sonet.bpm.config;

import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Slf4j
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Configuration
@ConfigurationProperties(prefix = "jira")
public class JiraConfig {

  private String baseUrl;
  private String apiToken;
  private Fields fields;

  @Getter
  @Setter
  @NoArgsConstructor
  @AllArgsConstructor
  public static class Fields {
    private String workingType;
    private String processInstanceID;
  }
  //  public String getBaseUrl() {
  //    return baseUrl;
  //  }
  //
  //  public void setBaseUrl(String baseUrl) {
  //    this.baseUrl = baseUrl;
  //  }
  //
  //  public String getApiToken() {
  //    return apiToken;
  //  }
  //
  //  public void setApiToken(String apiToken) {
  //    this.apiToken = apiToken;
  //  }
}
