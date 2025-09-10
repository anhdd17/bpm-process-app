package com.sonet.bpm.worker;

import com.sonet.bpm.service.BotNotificationService;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class BotServiceNotiHandler {

  @Autowired BotNotificationService botNotificationService;

  @JobWorker(type = "buildMessageContent")
  public void buildMessageContent(final JobClient client, final ActivatedJob job) {
    log.info("Handling buildMessageContent for process instance {}");
  }

  @JobWorker(type = "SendNotification")
  public void sendSoarBotMessage(final JobClient client, final ActivatedJob job) {
    log.info("🔔 Handling sendSoarBotMessage for process instance {}", job.getProcessInstanceKey());

    try {
      Map<String, Object> variables = job.getVariablesAsMap();
      log.info("📦 Variables for sendSoarBotMessage: {}", variables);

      // Lấy dữ liệu từ variables
      List<String> receivers = (List<String>) variables.getOrDefault("receivers", List.of());
      String messageContent = String.valueOf(variables.getOrDefault("message_content", ""));
      String messageTitle = String.valueOf(variables.getOrDefault("message_title", ""));
      Integer imageType =
          Integer.parseInt(String.valueOf(variables.getOrDefault("image_type", "2")));
      String apiKey = String.valueOf(variables.getOrDefault("x_api_key", ""));

      // Gọi hàm gửi message
      botNotificationService.sendMessageToSoarBot(
          receivers, messageContent, messageTitle, imageType, apiKey);

    } catch (Exception e) {
      log.error("❌ Exception occurred in sendSoarBotMessage", e);
      throw new RuntimeException("Exception occurred in sendSoarBotMessage", e);
    }
  }
}
