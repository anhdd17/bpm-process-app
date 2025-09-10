package com.sonet.bpm.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.config.ChangeConfig;
import com.sonet.bpm.config.JiraConfig;
import com.sonet.bpm.dto.Response;
import com.sonet.bpm.service.RetryTaskService;
import com.sonet.bpm.service.UserTaskService;
import com.sonet.bpm.util.RetryUtils;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
public class RestClient {

  @Value("${bpmTaskId.maxRetries}")
  private String maxRetries;

  @Value("${bpmTaskId.initialDelayMs}")
  private String initialDelayMs;

  private static final String QUESTION_KEY = "questionKey";
  private static final String ANSWER_KEY = "answer";

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper;
  private final ChangeConfig changeConfig;

  @Autowired private UserTaskService userTaskService;
  @Autowired private RetryTaskService retryTaskService;
  @Autowired private RetryUtils retryUtils;

  public RestClient(
      RestTemplate restTemplate,
      ObjectMapper objectMapper,
      ChangeConfig changeConfig,
      JiraConfig jiraConfig) {
    this.restTemplate = restTemplate;
    this.objectMapper = objectMapper;
    this.changeConfig = changeConfig;
  }

  public Response callGetTaskIdApiOldVersion(
      String processInstanceId, String jiraTaskKey, Map<String, String> extraParams) {
    log.info(
        "Processing getTaskId logic with processInstanceId: {}, jiraTaskKey: {}",
        processInstanceId,
        jiraTaskKey);
    if (isInvalidInput(processInstanceId, jiraTaskKey)) {
      return logAndReturnInvalidInputResponse(processInstanceId, jiraTaskKey);
    }
    // simulateProcessingDelay();
    try {
      //      String bpmTaskId = userTaskService.getActiveTaskIdByVariables(processInstanceId,
      // jiraTaskKey);
      int retry = Integer.parseInt(maxRetries);
      int initialDelay = Integer.parseInt(initialDelayMs);
      String bpmTaskId = retryGetTaskId(processInstanceId, jiraTaskKey, retry, initialDelay);
      log.info("🔍 Retrieved bpmTaskId: {} {}", bpmTaskId, processInstanceId);
      if (StringUtils.isEmpty(bpmTaskId)) {
        return logAndReturnFailedResponse(processInstanceId, jiraTaskKey);
      }
      List<Map<String, Object>> variables = prepareVariables(extraParams);
      userTaskService.completedTaskId(bpmTaskId, variables);
      Response response = new Response(bpmTaskId);
      log.info("📤 Returning success response: {}", response);
      return response;
    } catch (Exception e) {
      return logAndReturnErrorResponse(processInstanceId, jiraTaskKey, e);
    }
  }

  private String retryGetTaskId(
      String processInstanceId, String searchKey, int maxRetries, long initialDelayMs) {
    int attempt = 0;
    String bpmTaskId = null;
    long delayMs = initialDelayMs;

    while (attempt < maxRetries) {
      try {
        bpmTaskId = userTaskService.getActiveTaskIdByVariables(processInstanceId, searchKey);
      } catch (Exception e) {
        log.info(
            "Runtime exception when finding active task attempt {} processInstanceId {}",
            attempt,
            processInstanceId);
        throw new RuntimeException(e);
      }
      log.info(
          "🔍 Attempt {} - Retrieved bpmTaskId: {} processInstanceId {}",
          attempt + 1,
          bpmTaskId,
          processInstanceId);
      if (StringUtils.isNotEmpty(bpmTaskId)) {
        return bpmTaskId;
      }
      attempt++;
      if (attempt < maxRetries) {
        log.warn("🔄 Retrying to get bpmTaskId... (attempt {}/{})", attempt, maxRetries);
        try {
          Thread.sleep(delayMs);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          log.error("Retry interrupted", e);
          break;
        }
        delayMs *= 3;
      }
    }
    return bpmTaskId;
  }

  public Response callGetTaskIdApi(
      String processInstanceId,
      String jiraTaskKey,
      String sourceType,
      Map<String, String> extraParams) {

    log.info(
        "Processing getTaskId logic with processInstanceId: {}, jiraTaskKey: {}",
        processInstanceId,
        jiraTaskKey);

    if (isInvalidInput(processInstanceId, jiraTaskKey)) {
      return logAndReturnInvalidInputResponse(processInstanceId, jiraTaskKey);
    }

    try {

      // Retry cho bước getTaskId
      String bpmTaskId =
          retryUtils.retry(
              () -> userTaskService.getActiveTaskIdByVariables(processInstanceId, jiraTaskKey),
              StringUtils::isNotEmpty,
              "GetTaskId");

      if (StringUtils.isEmpty(bpmTaskId)) {
        retryTaskService.savePendingTask(
            processInstanceId, jiraTaskKey, sourceType, extraParams, "Task ID not found");
        return logAndReturnFailedResponse(processInstanceId, jiraTaskKey);
      }

      List<Map<String, Object>> variables = prepareVariables(extraParams);

      // Retry cho bước completeTask
      Boolean completed =
          retryUtils.retry(
              () -> {
                userTaskService.completedTaskId(bpmTaskId, variables);
                return true; // nếu không exception thì coi như thành công
              },
              success -> success,
              "CompleteTask");

      if (!completed) {
        retryTaskService.savePendingTask(
            processInstanceId, jiraTaskKey, sourceType, extraParams, "CompleteTask failed");
        return logAndReturnFailedResponse(processInstanceId, jiraTaskKey);
      }

      Response response = new Response(bpmTaskId);
      log.info("📤 Returning success response: {}", response);
      return response;

    } catch (Exception e) {
      retryTaskService.savePendingTask(
          processInstanceId, jiraTaskKey, sourceType, extraParams, e.getMessage());
      return logAndReturnErrorResponse(processInstanceId, jiraTaskKey, e);
    }
  }

  private boolean isInvalidInput(String processInstanceId, String jiraTaskKey) {
    return StringUtils.isEmpty(processInstanceId) || StringUtils.isEmpty(jiraTaskKey);
  }

  private Response logAndReturnInvalidInputResponse(String processInstanceId, String jiraTaskKey) {
    log.warn(
        "⚠️ Missing required parameters: processInstanceId={}, jiraTaskKey={}",
        processInstanceId,
        jiraTaskKey);
    return new Response(null, Response.STATUS_INPUT_INVALID);
  }

  private void simulateProcessingDelay() {
    try {
      Thread.sleep(2000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      log.warn("⏳ Processing delay interrupted", e);
    }
  }

  public List<Map<String, Object>> prepareVariables(Map<String, String> extraParams) {
    if (extraParams == null || extraParams.isEmpty()) {
      return Collections.emptyList();
    }
    return extraParams.entrySet().stream()
        .map(
            entry -> {
              Map<String, Object> varMap = new HashMap<>();
              varMap.put("name", entry.getKey());
              varMap.put("value", "\"" + entry.getValue() + "\"");
              return varMap;
            })
        .collect(Collectors.toList());
  }

  private Response logAndReturnFailedResponse(String processInstanceId, String jiraTaskKey) {
    log.warn(
        "⚠️ No active task found for processInstanceId={} and jiraTaskKey={}",
        processInstanceId,
        jiraTaskKey);
    Response response = new Response(null, Response.STATUS_FAILED);
    log.info("📤 Returning failed response: {}", response);
    return response;
  }

  private Response logAndReturnErrorResponse(
      String processInstanceId, String jiraTaskKey, Exception e) {
    log.error(
        "❌ Error processing request: processInstanceId={}, jiraTaskKey={}",
        processInstanceId,
        jiraTaskKey,
        e);
    return new Response(null, Response.STATUS_FAILED);
  }
}
