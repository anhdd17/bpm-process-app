package com.sonet.bpm.service;

import com.sonet.bpm.client.RestClient;
import com.sonet.bpm.dto.DocumentRequest;
import com.sonet.bpm.dto.ProcessDocumentResult;
import com.sonet.bpm.dto.Response;
import com.sonet.bpm.util.RetryUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class DocumentProcessService {
  private static final String TASK_TYPE = "PUBLISH_BRAND_NAME";
  @Autowired private RetryUtils retryUtils;
  @Autowired private UserTaskService userTaskService;
  @Autowired private RetryTaskService retryTaskService;
  @Autowired private RestClient restClient;

  public ProcessDocumentResult processDocument(DocumentRequest req) {
    log.info("DocumentRequest: {}", req);

    HashMap<String, String> variables = new HashMap<>();
    variables.put("documentBrandName", req.getBrandName());

    try {
      String taskId =
          retryUtils.retry(
              () ->
                  userTaskService.getUniqueUserTask(
                      req.getProcessInstanceKey(), req.getProcessDefinitionKey(), variables),
              StringUtils::isNotEmpty,
              "GetTaskId");

      if (taskId.isEmpty()) {
        retryTaskService.savePendingTask(
            req.getProcessInstanceKey(),
            req.getBrandName(),
            TASK_TYPE,
            variables,
            "Task ID not found");
        log.warn(
            "⚠️ No active task found for brandName={}, processInstanceId={}, processDefinition={}, fileUrl={}",
            req.getBrandName(),
            req.getProcessInstanceKey(),
            req.getProcessDefinitionKey(),
            req.getFileUrl());
        return new ProcessDocumentResult(false, null, "Task ID not found");
      }

      if (!completeAllTasks(req, taskId, variables)) {
        return new ProcessDocumentResult(false, null, "One or more tasks failed to complete");
      }

      log.info("✅ Document processed successfully: {}", taskId);
      return new ProcessDocumentResult(true, taskId, null);

    } catch (Exception e) {
      retryTaskService.savePendingTask(
          req.getProcessInstanceKey(), req.getBrandName(), TASK_TYPE, variables, e.getMessage());
      log.error("❌ Error while processing document", e);
      return new ProcessDocumentResult(false, null, e.getMessage());
    }
  }

  private boolean completeAllTasks(
      DocumentRequest req, String taskId, Map<String, String> variables) {
    Map<String, String> variablesCompleteTask = new HashMap<>(variables);
    variables.put("publicShareLink", req.getFileUrl());
    variables.put("referenceNumber", req.getReferenceNumber());
    variables.put("registerName", req.getRegisterName());
    variables.put("taxCode", req.getTaxCode());
    variables.put("address", req.getAddress());
    variables.put("effectiveDate", req.getEffectiveDate());
    List<Map<String, Object>> listVariablesComplete = restClient.prepareVariables(variables);
    boolean success =
        retryUtils.retry(
            () -> {
              userTaskService.completedTaskId(taskId, listVariablesComplete);
              return true;
            },
            result -> result,
            "CompleteTask-" + taskId);

    if (!success) {
      retryTaskService.savePendingTask(
          req.getProcessInstanceKey(),
          req.getBrandName(),
          TASK_TYPE,
          variablesCompleteTask,
          "CompleteTask failed for taskId=" + taskId);
      log.warn("⚠️ CompleteTask failed for taskId={} -> pending for retry", taskId);
      log.info("📤 Returning failed response: {}", new Response(null, Response.STATUS_FAILED));
      return false;
    }

    return true;
  }
}
