package com.sonet.bpm.worker;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.client.ToolsClient;
import com.sonet.bpm.config.SignetApiConfig;
import com.sonet.bpm.config.SignetTaskConfig;
import com.sonet.bpm.config.UserTaskBPMConfig;
import com.sonet.bpm.dto.GenerateAttachmentInfo;
import com.sonet.bpm.service.NextCloudService;
import com.sonet.bpm.service.SignetTaskService;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SignetTaskWorkerHandler {
  @Autowired private SignetTaskService signetTaskService;
  private final UserTaskBPMConfig userTaskBPMConfig;
  @Autowired private ToolsClient toolsClient;
  @Autowired NextCloudService nextCloudService;
  @Autowired SignetTaskConfig signetTaskConfig;

  @Autowired
  public SignetTaskWorkerHandler(UserTaskBPMConfig userTaskBPMConfig) {
    this.userTaskBPMConfig = userTaskBPMConfig;
  }

  @JobWorker(type = "createSignetTask")
  public void createSignetTask(final JobClient client, final ActivatedJob job)
      throws JsonProcessingException {
    log.info("📤 Creating task on Signet for processInstanceKey={}", job.getProcessInstanceKey());

    Map<String, Object> vars = job.getVariablesAsMap();

    String projectName = (String) vars.getOrDefault("projectName", "project-ldtt4");
    SignetApiConfig projectConfig = signetTaskConfig.getApis().get(projectName);

    if (projectConfig == null) {
      throw new IllegalArgumentException("Không tìm thấy config cho project: " + projectName);
    }
    GenerateAttachmentInfo attachmentInfo = parseGenerateAttachment(vars.get("generateAttachment"));
    String publicShareLink = handleAttachmentGeneration(vars, attachmentInfo);

    String title = (String) vars.getOrDefault("title", "No Title");
    String description = (String) vars.getOrDefault("description", "");
    String color = (String) vars.getOrDefault("color", "#888888");
    String assigneeId = (String) vars.getOrDefault("assignee_id", null);
    String priorityId = (String) vars.getOrDefault("priority_id", null);
    String taskDefinition = attachmentInfo.taskDefinition();

    // Append extra description if needed
    if (isMarkdownTableNeeded(taskDefinition)) {
      String tableMarkdown =
          generateMarkdownFromTable(vars.get("tableValues"), publicShareLink, taskDefinition);
      description += "\n" + tableMarkdown;
    }
    Map<String, Object> responseMap =
        signetTaskService.createTaskOnSignet(
            projectConfig, title, description, color, priorityId, assigneeId);
    Object taskId = extractTaskId(responseMap);
    signetTaskService.saveSignetTask(
        (String) taskId,
        vars.toString(),
        String.valueOf(job.getProcessInstanceKey()),
        taskDefinition);
    client
        .newCompleteCommand(job.getKey())
        .variables(Map.of("signetTaskId", taskId, "publicShareLink", publicShareLink))
        .send()
        .join();
  }

  private GenerateAttachmentInfo parseGenerateAttachment(Object generateAttachmentJson)
      throws JsonProcessingException {
    ObjectMapper objectMapper = new ObjectMapper();
    Map<String, String> map =
        objectMapper.readValue((String) generateAttachmentJson, new TypeReference<>() {});
    return new GenerateAttachmentInfo(
        map.getOrDefault("isGenerate", "no"),
        map.getOrDefault("fileName", ""),
        map.getOrDefault("useNextCloud", ""),
        map.getOrDefault("taskDefinition", ""));
  }

  private String handleAttachmentGeneration(Map<String, Object> vars, GenerateAttachmentInfo info) {
    if (!info.shouldGeneratePdf()) return (String) vars.getOrDefault("publicShareLink", "");

    String templateName = (String) vars.get("templateName");
    Object textValues = vars.get("textValues");
    Object tableValues = vars.get("tableValues");

    String base64 =
        toolsClient.callGeneratePdfAndEncodeBase64(templateName, textValues, tableValues);

    String originalFileName = info.fileName();
    String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    String extension = "";

    int dotIndex = originalFileName.lastIndexOf('.');
    if (dotIndex != -1) {
      extension = originalFileName.substring(dotIndex);
      originalFileName = originalFileName.substring(0, dotIndex);
    }

    String fileName = originalFileName + "_" + timestamp + extension;
    try {
      byte[] fileBytes = Base64.getDecoder().decode(base64);
      Path tempFile = Files.createTempDirectory("upload-temp-").resolve(fileName);
      Files.write(tempFile, fileBytes);
      String uploadedPath = nextCloudService.uploadFileToNextCloud(tempFile);
      Files.deleteIfExists(tempFile);
      return nextCloudService.createPublicShareLink(uploadedPath);
    } catch (IOException e) {
      throw new RuntimeException("Failed to save or upload file", e);
    } catch (Exception e) {
      throw new RuntimeException("Failed to create public share link", e);
    }
  }

  private boolean isMarkdownTableNeeded(String taskDefinition) {
    return taskDefinition.equalsIgnoreCase(userTaskBPMConfig.getCreate_task_ldtt4())
        || taskDefinition.equalsIgnoreCase(userTaskBPMConfig.getCreate_task_ldc())
        || taskDefinition.equalsIgnoreCase(userTaskBPMConfig.getCreate_task_xnhs());
  }

  private String generateMarkdownFromTable(Object tableValues, String link, String taskDefinition) {
    StringBuilder sb =
        userTaskBPMConfig.getCreate_task_xnhs().equalsIgnoreCase(taskDefinition)
            ? new StringBuilder()
            : new StringBuilder(": [Ấn vào đây](").append(link).append(")\n");
    Map<String, Object> tableMap = (Map<String, Object>) tableValues;
    List<Map<String, Object>> rows = (List<Map<String, Object>>) tableMap.get("table_dd");

    if (rows == null || rows.isEmpty()) {
      return sb.append("\nKhông có dữ liệu.\n").toString();
    }

    // Giữ thứ tự cột + chèn HTML nowrap cho tiêu đề cần giữ nguyên hàng
    Map<String, String> columnDisplayNames = new LinkedHashMap<>();
    columnDisplayNames.put("stt", "STT");
    columnDisplayNames.put("ten_dinh_danh", "Tên định danh");
    columnDisplayNames.put("ten_don_vi", "Tên đơn vị");
    columnDisplayNames.put("linh_vuc", "Lĩnh vực");

    List<String> columnKeys = new ArrayList<>(columnDisplayNames.keySet());

    // Header
    sb.append("| ");
    for (String key : columnKeys) {
      sb.append(columnDisplayNames.get(key)).append(" | ");
    }
    sb.append("\n| ");
    sb.append("---- | ".repeat(columnKeys.size()));
    sb.append("\n");

    // Rows
    for (Map<String, Object> row : rows) {
      sb.append("| ");
      for (String key : columnKeys) {
        sb.append(row.getOrDefault(key, "")).append(" | ");
      }
      sb.append("\n");
    }
    return sb.toString();
  }

  private Object extractTaskId(Map<String, Object> responseMap) {
    Map<String, Object> data = (Map<String, Object>) responseMap.get("data");
    return (data != null) ? data.get("id") : null;
  }

  @JobWorker(type = "dumpMethod")
  public void dumpMethod(final JobClient client, final ActivatedJob job) {
    log.info(
        "📤 Creating task on dumpMethod for processInstanceKey={}", job.getProcessInstanceKey());
    Map<String, Object> vars = job.getVariablesAsMap();
    String taskId = (String) vars.getOrDefault("taskId", "No Title");

    client.newCompleteCommand(job.getKey()).variables(Map.of("bpmTaskId", taskId)).send().join();
  }
}
