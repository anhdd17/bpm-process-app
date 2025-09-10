package com.sonet.bpm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.client.UserTaskClient;
import com.sonet.bpm.dto.Response;
import com.sonet.bpm.util.RetryUtils;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class UserTaskService {

  @Autowired UserTaskClient userTaskClient;
  @Autowired RetryUtils retryUtils;
  @Autowired RetryTaskService retryTaskService;
  private static final ObjectMapper objectMapper = new ObjectMapper();

  public String getActiveTaskIdByVariables(String processInstanceId, String keySearh)
      throws Exception {
    String bpmTaskId = userTaskClient.searchTaskByVariables(processInstanceId, keySearh);
    return bpmTaskId;
  }

  public String getUniqueUserTask(
      String processInstanceKey, String processDefinitionKey, HashMap<String, String> variables)
      throws Exception {
    return userTaskClient.searchUniqueUserTask(processInstanceKey, processDefinitionKey, variables);
  }

  public List<String> getListUserTasks(
      String processInstanceKey, String processDefinitionKey, Map<String, String> variables)
      throws Exception {
    return userTaskClient.searchListUserTasks(processInstanceKey, processDefinitionKey, variables);
  }

  public void completedTaskId(String taskId, List<Map<String, Object>> variables) throws Exception {
    log.info("Process completed task with {}", taskId);
    userTaskClient.completedTask(taskId, variables);
    log.info("Action is successfully");
  }

  public void completedTaskIdV2(String taskId, Map<String, Object> variables) throws Exception {
    log.info("Process completed task with {}", taskId);
    userTaskClient.completeTaskV2(taskId, variables, "");
    log.info("Action is successfully");
  }

  public String searchUserTaskByProperties(String processInstanceId, String task_definition_id)
      throws Exception {
    String bpmTaskId =
        userTaskClient.searchUserTaskByProperties(processInstanceId, task_definition_id);
    return bpmTaskId;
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

  public List<Map<String, Object>> prepareVariablesFromJson(String extraParamsJson) {
    if (extraParamsJson == null || extraParamsJson.isBlank()) {
      return List.of();
    }

    try {
      ObjectMapper objectMapper = new ObjectMapper();
      Map<String, String> extraParams =
          objectMapper.readValue(extraParamsJson, new TypeReference<>() {});
      return prepareVariables(extraParams);
    } catch (Exception e) {
      log.error("❌ Failed to parse extraParamsJson: {}", extraParamsJson, e);
      return List.of();
    }
  }

  public Response completeUserTaskOldVersion(
      String processInstanceKey, String keyComplete, Map<String, String> extraParams) {
    log.info(
        "Processing getTaskId logic with processInstanceId: {}, keyComplete: {}",
        processInstanceKey,
        keyComplete);
    try {
      String bpmTaskId = searchUserTaskByProperties(processInstanceKey, keyComplete);
      List<Map<String, Object>> variables = prepareVariables(extraParams);
      completedTaskId(bpmTaskId, variables);
      Response response = new Response(bpmTaskId);
      log.info("📤 Returning success response: {}", response);
      return response;
    } catch (Exception e) {
      throw new RuntimeException("Exception when completeUserTask", e);
    }
  }

  public Response completeUserTask(
      String processInstanceKey,
      String keyComplete,
      String sourceType,
      Map<String, String> extraParams,
      boolean allowInsertPending) {

    log.info(
        "Processing getTaskId logic with processInstanceId: {}, keyComplete: {}",
        processInstanceKey,
        keyComplete);

    try {
      // Retry tìm bpmTaskId (tối đa 5 lần, delay 2s)
      String bpmTaskId =
          retryUtils.retry(
              () -> {
                String taskId = searchUserTaskByProperties(processInstanceKey, keyComplete);
                if (taskId == null || taskId.isBlank()) {
                  throw new RuntimeException("Task ID is null or blank");
                }
                return taskId;
              },
              Objects::nonNull,
              "SearchTaskId");

      // Chuẩn bị biến variables
      List<Map<String, Object>> variables = prepareVariables(extraParams);

      // Retry gọi completedTaskId (tối đa 5 lần, delay 2s)
      boolean success =
          Boolean.TRUE.equals(
              retryUtils.retry(
                  () -> {
                    completedTaskId(bpmTaskId, variables);
                    return true;
                  },
                  result -> result,
                  "CompleteTask"));

      if (!success) {
        if (allowInsertPending) {
          HashMap<String, String> paramsSearch = new HashMap<>();
          // ✅ Chỉ insert khi gọi từ luồng chính
          retryTaskService.savePendingTaskIfNotExists(
              processInstanceKey,
              keyComplete,
              sourceType,
              paramsSearch,
              extraParams,
              "CompleteTask failed after retries");
        }
        log.warn("❌ Task [{}] marked for retry", keyComplete);
      }

      return new Response(bpmTaskId);

    } catch (Exception e) {
      log.error("❌ Exception when completeUserTask: {}", e.getMessage(), e);
      throw new RuntimeException("Exception when completeUserTask", e);
    }
  }

  public Response completeUserTaskV2(
      String processInstanceKey,
      String keyComplete,
      String sourceType,
      HashMap<String, String> paramsSearch,
      Map<String, String> extraParams,
      boolean allowInsertPending) {

    log.info(
        "Processing completeUserTaskV2 logic with processInstanceId: {}, keyComplete: {}",
        processInstanceKey,
        keyComplete);

    try {
      // Retry tìm bpmTaskId (tối đa 5 lần, delay 2s)
      String bpmTaskId =
          retryUtils.retry(
              () -> {
                String taskId = getUniqueUserTask(processInstanceKey, "", paramsSearch);
                if (taskId == null || taskId.isBlank()) {
                  throw new RuntimeException("Task ID is null or blank");
                }
                return taskId;
              },
              Objects::nonNull,
              "SearchTaskId");

      // Chuẩn bị biến variables

      List<Map<String, Object>> variables = prepareVariables(extraParams);

      // Retry gọi completedTaskId (tối đa 5 lần, delay 2s)
      boolean success =
          Boolean.TRUE.equals(
              retryUtils.retry(
                  () -> {
                    completedTaskId(bpmTaskId, variables);
                    return true;
                  },
                  result -> result,
                  "CompleteTask"));

      if (!success) {
        if (allowInsertPending) { // ✅ Chỉ insert khi gọi từ luồng chính
          retryTaskService.savePendingTaskIfNotExists(
              processInstanceKey,
              keyComplete,
              sourceType,
              paramsSearch,
              extraParams,
              "CompleteTask failed after retries");
        }
        log.warn("❌ Task [{}] marked for retry", keyComplete);
      }

      return new Response(bpmTaskId);

    } catch (Exception e) {
      log.error("❌ Exception when completeUserTask: {}", e.getMessage(), e);
      throw new RuntimeException("Exception when completeUserTask", e);
    }
  }

  public static String convertMapToJson(Map<String, String> map) {
    try {
      return objectMapper.writeValueAsString(map);
    } catch (JsonProcessingException e) {
      throw new RuntimeException("Error converting Map to JSON", e);
    }
  }
}
