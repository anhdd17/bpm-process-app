package com.sonet.bpm.service;

import com.sonet.bpm.client.RestClient;
import com.sonet.bpm.config.ChangeConfig;
import com.sonet.bpm.config.CommonVariables;
import com.sonet.bpm.dto.Response;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ChangeManagementService {
  @Autowired ProcessInstanceService processInstanceService;
  @Autowired private ChangeConfig changeConfig;
  @Autowired private ConfigurationService configurationService;
  @Autowired private RestClient restClient;

  public Map<String, Object> processBusinessForChangeProcess(
      String workingType,
      String projectId,
      String issueId,
      String parentIssueId,
      String issueStatus,
      Map<String, Object> variables) {
    Map<String, String> extraParams = new HashMap<>();
    switch (workingType) {
      case "NULL":
        handleNullWorkingType(issueId, parentIssueId, issueStatus, workingType, variables);
        break;
      default:
        handleDefaultCase(workingType, parentIssueId, issueId, issueStatus, variables, extraParams);
    }
    return Collections.emptyMap();
  }

  private void handleNullWorkingType(
      String issueId,
      String parentIssueId,
      String issueStatus,
      String workingType,
      Map<String, Object> variables) {
    startTriggerProcessInstance(
        changeConfig.getProcessDefinitionId(),
        issueId,
        parentIssueId,
        issueStatus,
        workingType,
        variables);
  }

  private void handleDefaultCase(
      String workingType,
      String parentIssueId,
      String issueId,
      String issueStatus,
      Map<String, Object> variables,
      Map<String, String> extraParams) {
    log.info("Processing default case...");
    String processInstanceID =
        getVariableValue(variables, CommonVariables.PROCESS_INSTANCE_ID, "default_value");
    String issueKey = getVariableValue(variables, CommonVariables.ISSUE_KEY, "default_value");
    processExtraParams(issueStatus, variables, extraParams);
    log.info("Extra params after processing: {}", extraParams);
    if (!configurationService.isValidIssueEvent(workingType, issueStatus)) {
      log.warn(
          "Issue status '{}' is not valid for working type '{}'. Process will not start.",
          issueStatus,
          workingType);
      return;
    }
    String actionType = configurationService.getActionType(workingType);
    try {
      Thread.sleep(2000); // Sleep for 2 seconds
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt(); // Restore interrupted state
      log.warn("Thread was interrupted", e);
    }
    if ("sendEventMessage".equalsIgnoreCase(actionType)) {
      handleSendEventMessage(parentIssueId, issueId, workingType, issueStatus, variables);
    } else if ("callAPIEndUserTask".equalsIgnoreCase(actionType)) {
      handleCallAPIEndUserTask(processInstanceID, issueKey, extraParams);
    } else {
      log.warn("Unknown action type: {} for working type: {}", actionType, workingType);
    }
  }

  private void handleCallAPIEndUserTask(
      String processInstanceID, String issueKey, Map<String, String> extraParams) {
    Response response =
        restClient.callGetTaskIdApi(processInstanceID, issueKey, "OCM_USER_TASK", extraParams);
    if (response.getStatus() == Response.STATUS_SUCCESS) {
      log.info("Successfully fetched and completed task: {}", response.getResult());
    } else {
      log.warn("Failed to fetch task: {}", response.getMessage());
    }
  }

  private void handleSendEventMessage(
      String parentIssueId,
      String issueId,
      String workingType,
      String issueStatus,
      Map<String, Object> variables) {
    String correlationKey = buildCorrelationKey(parentIssueId, issueId);
    String eventName = configurationService.getEventNameMapping(workingType, issueStatus);
    sendTriggerEventToProcessInstance(correlationKey, eventName, variables);
    log.info("Triggered event '{}' with correlation key '{}'.", eventName, correlationKey);
  }

  private void startTriggerProcessInstance(
      String processDefinitionId,
      String issueId,
      String parentIssueId,
      String issueStatus,
      String workingType,
      Map variablesInput) {
    processInstanceService.startProcessInstance(
        processDefinitionId, issueId, parentIssueId, issueStatus, workingType, variablesInput);
  }

  private String getVariableValue(Map<String, Object> variables, String key, String defaultValue) {
    try {
      return Objects.toString(variables.get(key), defaultValue);
    } catch (Exception e) {
      log.error("Error retrieving key {} from variables: {}", key, e.getMessage());
      return defaultValue;
    }
  }

  private void processExtraParams(
      String issueStatus, Map<String, Object> variables, Map<String, String> extraParams) {
    extraParams.put("changeManagerStatus", issueStatus);
    extraParams.put(
        CommonVariables.JIRA_ASSIGNEE_APPROVE_NAME, String.valueOf(variables.get("assignee")));
    extraParams.put(
        CommonVariables.JIRA_ISSUE_STATUS, String.valueOf(variables.get("issueStatus")));
  }

  private String buildCorrelationKey(String processInstanceId, String jiraId) {
    return processInstanceId + "_" + jiraId;
  }

  private void sendTriggerEventToProcessInstance(
      String correlationKey, String eventName, Map variablesInput) {
    log.info(
        "Sending event message with parameters - Event Name: {}, Correlation Key: {}, Variables: {}",
        eventName,
        correlationKey,
        variablesInput);
    processInstanceService.sendEventMessage(eventName, correlationKey, variablesInput);
  }

  private void handleChangeManagementApproval(String issueStatus) {
    String event = "Jira_Change_Manager_Recheck";
    Map<String, String> map = new HashMap<>();
    if ("Approve".equalsIgnoreCase(issueStatus)) {
      log.info("Continuing the approval process...");
      map.put("changeManagerStatus", "OK");
    } else if ("Cancel".equalsIgnoreCase(issueStatus)) {
      log.info("Stopping process due to cancellation...");
      map.put("changeManagerStatus", "NOK");
    }
    sendTriggerEventToProcessInstance(event, event, map);
  }
}
