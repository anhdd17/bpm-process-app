package com.sonet.bpm.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SignetApiConfig {
  private String url;
  private String bearerToken;
  private String kafkaTopic;
  private String kafkaGroup;
  private String kafkaTopicConsume;
}
