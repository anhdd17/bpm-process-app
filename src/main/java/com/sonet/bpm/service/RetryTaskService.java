package com.sonet.bpm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.model.PendingUserTaskRetry;
import com.sonet.bpm.repository.RetryTaskRepository;
import java.time.LocalDateTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetryTaskService {

  private final RetryTaskRepository retryTaskRepository;
  private final ObjectMapper objectMapper;

  public void savePendingTask(
      String processInstanceId,
      String userTaskKey,
      String sourceType,
      Map<String, String> extraParams,
      String errorMessage) {
    try {
      PendingUserTaskRetry task =
          PendingUserTaskRetry.builder()
              .processInstanceId(processInstanceId)
              .userTaskKey(userTaskKey)
              .extraParamsJson(objectMapper.writeValueAsString(extraParams))
              .retryCount(0)
              .sourceType(sourceType)
              .lastErrorMessage(errorMessage)
              .createdAt(LocalDateTime.now())
              .updatedAt(LocalDateTime.now())
              .build();
      retryTaskRepository.save(task);
    } catch (JsonProcessingException e) {
      throw new RuntimeException("Error serializing extraParams", e);
    }
  }

  public void savePendingTaskIfNotExists(
      String processInstanceKey,
      String keyComplete,
      String sourceType,
      HashMap<String, String> paramsSearch,
      Map<String, String> extraParams,
      String errorMessage)
      throws JsonProcessingException {
    boolean exists =
        retryTaskRepository.existsByProcessInstanceIdAndUserTaskKeyAndSourceType(
            processInstanceKey, keyComplete, sourceType);

    if (!exists) {
      PendingUserTaskRetry task = new PendingUserTaskRetry();
      task.setProcessInstanceId(processInstanceKey);
      task.setUserTaskKey(keyComplete);
      task.setSourceType(sourceType);
      task.setExtraParamsJson(objectMapper.writeValueAsString(extraParams));
      task.setParamsSearch(objectMapper.writeValueAsString(paramsSearch));
      task.setLastErrorMessage(errorMessage);
      task.setRetryCount(0);
      task.setRetryStatus("PENDING");
      retryTaskRepository.save(task);
    } else {
      log.info("⚠ Task already exists in retry table, skipping insert");
    }
  }
}
