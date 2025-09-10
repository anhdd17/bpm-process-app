package com.sonet.bpm.config;

import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "signet")
@Getter
@Setter
public class SignetTaskConfig {
  private Map<String, SignetApiConfig> apis;
}
