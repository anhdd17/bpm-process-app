package com.sonet.bpm.config;

import java.util.*;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@ConfigurationProperties(prefix = "camunda")
@Data
@Component
public class CamundaConfig {
  private List<String> startProcessEvents = new ArrayList<>();
  private List<SendEventMessage> sendEventMessage = new ArrayList<>();
  private List<String> endUserTask = new ArrayList<>();

  public boolean isStartProcessEvent(String eventCode) {
    return startProcessEvents.stream().anyMatch(e -> e.equalsIgnoreCase(eventCode));
  }

  public boolean isSendEventMessage(String eventCode) {
    return sendEventMessage.stream()
        .map(SendEventMessage::getEvent)
        .anyMatch(e -> e != null && e.equalsIgnoreCase(eventCode));
  }

  public boolean isEndUserTask(String eventCode) {
    return endUserTask.stream().anyMatch(e -> e.equalsIgnoreCase(eventCode));
  }

  @Data
  public static class SendEventMessage {
    private String event;
    private String messageName;
  }
}
