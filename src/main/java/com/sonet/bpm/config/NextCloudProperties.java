package com.sonet.bpm.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "nextcloud")
public class NextCloudProperties {
  private String baseUrl;
  private String username;
  private String password;
  private String documentPath;
  private String shareApiPath;
  private String directory;
}
