package com.sonet.bpm.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.dto.jira.JiraWebhookPayload;
import com.sonet.bpm.service.JiraWorkManagementService;
import java.util.HashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class JiraIssueConsumer {
  @Autowired private JiraWorkManagementService jiraWorkManagementService;

  @KafkaListener(topics = "${kafka.topics.jwm}", groupId = "${kafka.groups.jwm}")
  public void consume(HashMap<String, Object> payload, @Header(KafkaHeaders.OFFSET) long offset) {
    try {
      log.info("📥 Received JWM raw event at offset={}: {}", offset, payload);
      // Convert HashMap → JSON → DTO
      ObjectMapper mapper = new ObjectMapper();
      JiraWebhookPayload event = mapper.convertValue(payload, JiraWebhookPayload.class);

      log.info("✅ Parsed JiraWebhookPayload: {}", event);
      jiraWorkManagementService.processStoryTriggerFromJiraHook(event, payload);
      // jiraService.processEvent(event);

    } catch (Exception e) {
      log.error("❌ Error processing message offset : {}", offset, e);
      throw new RuntimeException("Failed to process JWM webhook...", e);
    }
  }
}
