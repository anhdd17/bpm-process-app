package com.sonet.bpm.scheduler;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.client.RestClient;
import com.sonet.bpm.model.PendingUserTaskRetry;
import com.sonet.bpm.repository.RetryTaskRepository;
import com.sonet.bpm.service.UserTaskService;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PendingUserTaskRetryJob {
  private static final int MAX_RETRY_COUNT = 5; // ✅ giới hạn retry
  private final RetryTaskRepository retryTaskRepository;
  private final UserTaskService userTaskService;
  private final RestClient restClient;
  private final ObjectMapper objectMapper = new ObjectMapper();

  @Scheduled(fixedRateString = "#{${bpmTaskId.jobConfigMinutes} * 60 * 1000}")
  public void retryPendingTasks() {
    List<PendingUserTaskRetry> pendingTasks = retryTaskRepository.findPendingTasks();

    if (pendingTasks.isEmpty()) {
      log.info("No pending tasks found to retry");
      return;
    }

    log.info("Found {} pending tasks to retry", pendingTasks.size());

    for (PendingUserTaskRetry task : pendingTasks) {
      log.info(
          "▶ Processing retry for taskId={} processInstanceId={}",
          task.getId(),
          task.getProcessInstanceId());
      try {
        if ("BRAND_NAME_USER_TASK".equals(task.getSourceType())) {
          handleBrandNameUserTask(task);
        } else if ("PUBLISH_BRAND_NAME".equals(task.getSourceType())) {
          handleCommonUserTask(task);
        } else {
          handleOtherUserTask(task);
        }
      } catch (Exception e) {
        log.error("Failed to retry task {}", task.getId(), e);
        incrementRetryCount(task, e.getMessage());
      }
    }
  }

  private void handleCommonUserTask(PendingUserTaskRetry task) throws Exception {
    Map<String, String> extraParamsMap = convertJsonSafely(task.getExtraParamsJson(), task.getId());
    String bpmTaskId =
        userTaskService.getUniqueUserTask(
            task.getProcessInstanceId(), "", (HashMap<String, String>) extraParamsMap);

    if (bpmTaskId == null || bpmTaskId.isBlank()) {
      log.warn("⚠ Task not yet available for completion: {}", task.getId());
      incrementRetryCount(task, "Task ID still not found");
      return;
    }
    List<Map<String, Object>> listVariablesComplete = restClient.prepareVariables(extraParamsMap);
    //    (HashMap<String, String>) extraParamsMap
    //    List<Map<String, Object>> variables =
    //        userTaskService.prepareVariablesFromJson(task.getExtraParamsJson());

    try {
      userTaskService.completedTaskId(bpmTaskId, listVariablesComplete);
      markTaskSuccess(task);
      log.info("Successfully completed and updated pending task {}", task.getId());
    } catch (Exception e) {
      log.error("Failed to complete taskId for task {}: {}", task.getId(), e.getMessage(), e);
      incrementRetryCount(task, e.getMessage());
    }
  }

  private void handleBrandNameUserTask(PendingUserTaskRetry task) {
    Map<String, String> extraParamsMap = convertJsonSafely(task.getExtraParamsJson(), task.getId());
    try {
      userTaskService.completeUserTask(
          task.getProcessInstanceId(),
          task.getUserTaskKey(),
          "BRAND_NAME_USER_TASK",
          extraParamsMap,
          false); // ✅ Cron job gọi -> không insert pending mới
      markTaskSuccess(task);
      log.info(
          "Successfully completed BRAND_NAME_USER_TASK and updated status for task {}",
          task.getId());
    } catch (Exception e) {
      log.error(
          "Failed to complete BRAND_NAME_USER_TASK for task {}: {}",
          task.getId(),
          e.getMessage(),
          e);
      task.setRetryCount(task.getRetryCount() + 1);
      task.setLastErrorMessage(e.getMessage());

      if (task.getRetryCount() >= MAX_RETRY_COUNT) {
        task.setRetryStatus("FAILED");
        log.warn("Task {} marked as FAILED after max retries", task.getId());
      }
      retryTaskRepository.save(task);
    }
  }

  private void handleOtherUserTask(PendingUserTaskRetry task) throws Exception {
    String bpmTaskId =
        userTaskService.getActiveTaskIdByVariables(
            task.getProcessInstanceId(), task.getUserTaskKey());

    if (bpmTaskId == null || bpmTaskId.isBlank()) {
      log.warn("Task not yet available for completion: {}", task.getId());
      incrementRetryCount(task, "Task ID still not found");
      return;
    }

    List<Map<String, Object>> variables =
        userTaskService.prepareVariablesFromJson(task.getExtraParamsJson());

    try {
      userTaskService.completedTaskId(bpmTaskId, variables);
      markTaskSuccess(task);
      log.info("Successfully completed and updated pending task {}", task.getId());
    } catch (Exception e) {
      log.error("❌ Failed to complete taskId for task {}: {}", task.getId(), e.getMessage(), e);
      incrementRetryCount(task, e.getMessage());
    }
  }

  private Map<String, String> convertJsonSafely(String json, Long taskId) {
    if (json == null || json.isBlank()) {
      return Map.of();
    }
    try {
      return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
    } catch (Exception e) {
      log.error(
          "Failed to convert extraParamsJson to Map for task {}: {}", taskId, e.getMessage(), e);
      return Map.of();
    }
  }

  private void markTaskSuccess(PendingUserTaskRetry task) {
    task.setRetryStatus("SUCCESS");
    task.setUpdatedAt(LocalDateTime.now());
    retryTaskRepository.save(task);
  }

  private void incrementRetryCount(PendingUserTaskRetry task, String errorMessage) {
    int currentCount = task.getRetryCount() == null ? 0 : task.getRetryCount();
    task.setRetryCount(currentCount + 1);
    task.setLastErrorMessage(errorMessage);
    task.setUpdatedAt(LocalDateTime.now());

    if (task.getRetryCount() >= MAX_RETRY_COUNT) {
      task.setRetryStatus("FAILED");
      log.warn("Task {} marked as FAILED after max retries", task.getId());
    }
    retryTaskRepository.save(task);
  }
}
