package com.sonet.bpm.worker;

import com.sonet.bpm.config.CommonVariables;
import com.sonet.bpm.config.NextCloudProperties;
import com.sonet.bpm.dto.BlockchainInfo;
import com.sonet.bpm.dto.BrandnameIssueRequest;
import com.sonet.bpm.dto.BrandnameIssueResponse;
import com.sonet.bpm.service.*;
import com.sonet.bpm.util.JsonUtil;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NotificationProcessHandler {
  @Autowired NotificationService notificationService;
  @Autowired ContentService contentService;
  @Autowired EmailService emailService;
  @Autowired NextCloudService nextCloudService;
  @Autowired NextCloudProperties nextCloudProperties;
  @Autowired JsonUtil jsonUtil;

  @Autowired BrandnameApiService brandnameApiService;

  @JobWorker(type = "sendNotification")
  public void sendNotification(final JobClient client, final ActivatedJob job) {

    System.out.println("Check Case History Task Started");
    final Map<String, Object> variables = job.getVariablesAsMap();
    String messageTemplate =
        String.valueOf(variables.get(CommonVariables.NOTIFICATION_MESSAGE_TEMPLATE));
    List<String> participants =
        (List<String>) (variables.get(CommonVariables.NOTIFICATION_PARTICIPANTS));
    // List<String> lsParticipant = JsonUtil.convertStringToArray(participants);
    String notificationMethod = String.valueOf(variables.get(CommonVariables.NOTIFICATION_METHOD));
    log.info(
        "notification with parameters {},{},{}", messageTemplate, participants, notificationMethod);
    // build content for message
    String messageContent =
        contentService.buildNotificationContent(variables, messageTemplate, notificationMethod);
    // send notification services, if sent notification fail then throws exception.
    notificationService.sendNotification(
        messageTemplate, notificationMethod, participants, messageContent);
    client.newCompleteCommand(job.getKey()).send().join();
    System.out.println("Check Case History Task Completed");
  }

  @JobWorker(type = "sendEmailToUserUpdate")
  public void sendEmailToUser(final JobClient client, final ActivatedJob job) {
    try {
      Map<String, Object> vars = job.getVariablesAsMap();
      // Get basic information
      String templateName = (String) vars.getOrDefault("templateName", "email_nop_le_phi.ftl");
      String subjectEmail = (String) vars.getOrDefault("subjectEmail", "Thông báo từ hệ thống");
      String emailReceiver =
          (String) vars.getOrDefault("emailReceiver", "anhddhe170353@fpt.edu.vn");
      List<String> receivers =
          Arrays.stream(emailReceiver.split(",")).map(String::trim).collect(Collectors.toList());

      String filePath = (String) vars.getOrDefault("filePath", null);

      // Delete variables not need in model
      Set<String> reservedKeys =
          Set.of("templateName", "subjectEmail", "emailReceiver", "filePath");
      Map<String, Object> model =
          vars.entrySet().stream()
              .filter(e -> !reservedKeys.contains(e.getKey()))
              .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

      // send email
      emailService.sendHtmlEmail(receivers, model, filePath, subjectEmail, templateName);
      log.info("✅ Gửi email thành công với template: {}", templateName);

    } catch (Exception e) {
      log.error("❌ Lỗi khi gửi email:", e);
    }
  }

  @JobWorker(type = "sendEmailToUserParallel")
  public void sendEmailToUserWithoutAttachment(final JobClient client, final ActivatedJob job) {
    try {
      Map<String, Object> vars = job.getVariablesAsMap();

      String templateName = (String) vars.getOrDefault("templateName", "email_nop_le_phi.ftl");
      String subjectEmail = (String) vars.getOrDefault("subjectEmail", "Thông báo từ hệ thống");
      String filePath = (String) vars.getOrDefault("filePath", null);
      // Lấy payload là một object duy nhất
      Map<String, Object> payload = (Map<String, Object>) vars.get("payload");
      if (payload == null || payload.isEmpty()) {
        log.warn("⚠️ Payload không tồn tại hoặc rỗng.");
        return;
      }
      String emailReceiver = (String) vars.getOrDefault("emailReceiver", "");
      if (emailReceiver == null || emailReceiver.isBlank()) {
        log.warn("⚠️ Bỏ qua vì không có email.");
        return;
      }
      // Tách danh sách người nhận nếu có nhiều email ngăn cách bởi dấu phẩy
      List<String> emailList =
          Arrays.stream(emailReceiver.split(","))
              .map(e -> e == null ? "" : e.strip())
              .filter(e -> !e.isEmpty())
              .collect(Collectors.toList());

      if (emailList.isEmpty()) {
        log.warn("⚠️ Không có email hợp lệ sau khi xử lý.");
        return;
      }
      // Gửi email
      emailService.sendHtmlEmail(emailList, payload, filePath, subjectEmail, templateName);
      log.info("✅ Đã gửi email tới: {}", String.join(", ", emailList));
    } catch (Exception e) {
      log.error("❌ Lỗi khi gửi email hàng loạt:", e);
    }
  }

}
