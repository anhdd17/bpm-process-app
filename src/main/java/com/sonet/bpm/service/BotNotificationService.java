package com.sonet.bpm.service;

import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@Slf4j
public class BotNotificationService {
  private final RestTemplate restTemplate = new RestTemplate();

  @Value("${service-notification-bot.url}")
  private String notificationBotUrl;

  public void sendMessageToSoarBot(
      List<String> receivers, String content, String title, int imageType, String apiKey) {

    RestTemplate restTemplate = new RestTemplate();

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("x-api-key", apiKey);

    Map<String, Object> body = new HashMap<>();
    body.put("receivers", receivers);
    body.put("message_content", content);
    body.put("message_title", title);
    body.put("image_type", imageType);

    HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

    try {
      ResponseEntity<String> response =
          restTemplate.postForEntity(notificationBotUrl, request, String.class);
      log.info(
          "✅ Sent message to SoarBot. Status: {}, Response: {}",
          response.getStatusCode(),
          response.getBody());
    } catch (Exception e) {
      log.error("❌ Failed to send message to SoarBot", e);
      throw new RuntimeException("Failed to send message to SoarBot", e);
    }
  }
}
