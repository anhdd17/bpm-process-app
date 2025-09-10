package com.sonet.bpm.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "status-mapping")
@Getter
@Setter
public class SignetStatusIdConfig {
  private String waiting;
  private String accept;
  private String reject;
  private String cbvtAccept;
}
