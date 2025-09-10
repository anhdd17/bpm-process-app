package com.sonet.bpm.service;

import com.sonet.bpm.client.RestClient;
import com.sonet.bpm.config.CommonVariables;
import com.sonet.bpm.config.DayoffConfig;
import com.sonet.bpm.dto.Response;
import java.util.*;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class DayoffService {
  @Autowired ProcessInstanceService processInstanceService;
  @Autowired private DayoffConfig dayoffConfig;
  @Autowired private ConfigurationService configurationService;
  @Autowired private RestClient restClient;
  @Autowired private IssueProcessInstanceService issueProcessInstanceService;

  public Map<String, Object> processBusinessForDayoffProcess(
      String issueId, String webhookEvent, Map<String, Object> variables, String commandRestart) {
    log.info("Dayoff process variables from Integration app {}", variables);
    String issueKey = getVariableValue(variables, CommonVariables.ISSUE_KEY, "default_value");
    if (commandRestart.equalsIgnoreCase("startRunningAgain")) {
      boolean isDeletedIssueKey = issueProcessInstanceService.deleteByIssueKey(issueKey);
      log.info(
          "Start restarting process instance and deleting record having issueKey is {} then return {}",
          issueKey,
          isDeletedIssueKey);
      handleNullWorkingType(issueId, "jira:issue_created", variables);
    }
    String from = Objects.toString(variables.get("fromString"), "");
    String to = Objects.toString(variables.get("toString"), "");
    log.info("fromStatus log for debugging in prod {}", from);
    log.info("toStatus log for debugging in prod {}", to);
    String processInstanceId =
        issueProcessInstanceService
            .getByIssueKey(issueKey)
            .map(instance -> String.valueOf(instance.getProcessInstanceId()))
            .orElse("");
    if (!from.isEmpty() && !to.isEmpty()) {
      log.info("fromString and toString are not empty");
      if (!to.equalsIgnoreCase("Closed")) {
        boolean updateRows = issueProcessInstanceService.updateIssueStatus(issueKey, to);
      }
    }

    Map<String, String> issuesStatusMap = getIssuesStatusMap(dayoffConfig.getLsIssuesStatus());

    String waitingForTeamleadApprove = issuesStatusMap.get("waitingForTeamleadApprove");
    String waitingForApproval = issuesStatusMap.get("waitingForBoDApprove");
    String waitingForSupport = issuesStatusMap.get("waitingForHrApprove");
    String resolved = issuesStatusMap.get("resolved");
    String inProgress = issuesStatusMap.get("inProgress");
    String canceled = issuesStatusMap.get("canceled");
    String closed = issuesStatusMap.get("closed");

    if ((waitingForTeamleadApprove + "->" + waitingForApproval)
        .equalsIgnoreCase(from + "->" + to)) {
      triggerTask(
          processInstanceId,
          issueKey,
          Map.of("teamleadApprovalResult", "yes", "final_result", "yes"),
          "Trigger complete task from teamlead approve to BoD approve");
    } else if ((waitingForTeamleadApprove + "->" + canceled).equalsIgnoreCase(from + "->" + to)) {
      triggerTask(
          processInstanceId,
          issueKey,
          Map.of("teamleadApprovalResult", "no", "final_result", "no"),
          "Trigger complete task from teamlead to cancel");
    } else if ((waitingForApproval + "->" + waitingForSupport).equalsIgnoreCase(from + "->" + to)) {
      triggerTask(
          processInstanceId,
          issueKey,
          Map.of("final_result", "yes"),
          "Trigger complete task from Bod to HR");
    } else if ((waitingForApproval + "->" + canceled).equalsIgnoreCase(from + "->" + to)) {
      triggerTask(
          processInstanceId, issueKey, Map.of("final_result", "no"), "Trigger complete task");
    } else if ((waitingForSupport + "->" + resolved).equalsIgnoreCase(from + "->" + to)) {
      triggerTask(
          processInstanceId,
          issueKey,
          Map.of("final_result", "yes"),
          "Trigger complete task when HR Approve");
    } else if ((waitingForSupport + "->" + canceled).equalsIgnoreCase(from + "->" + to)) {
      triggerTask(
          processInstanceId,
          issueKey,
          Map.of("final_result", "no"),
          "Trigger complete task when HR Approve");
    } else {
      if (closed.equalsIgnoreCase(to)) {
        log.info("Trigger send message to end process when issue service was closed");
        sendTriggerEventToProcessInstance(
            buildCorrelationKey(processInstanceId, issueId),
            "WaitingResolvedRequest",
            new HashMap<>());
      }
      //      else if (canceled.equalsIgnoreCase(to)) {
      //        log.info(
      //            "Trigger cancel process with id {} when issue service was canceled",
      // processInstanceId);
      //        processInstanceService.cancelProcessInstance(processInstanceId);
      //      }
      else if ("jira:issue_created".equalsIgnoreCase(webhookEvent)) {
        handleNullWorkingType(issueId, webhookEvent, variables);
      }
    }

    return Collections.emptyMap();
  }

  private Map<String, String> getIssuesStatusMap(List<Map<String, String>> lsIssuesStatus) {
    Map<String, String> issuesStatusMap = new HashMap<>();
    if (lsIssuesStatus != null) {
      for (Map<String, String> status : lsIssuesStatus) {
        issuesStatusMap.putAll(status);
      }
    }
    return issuesStatusMap;
  }

  private void triggerTask(
      String processInstanceId,
      String issueKey,
      Map<String, Object> additionalVars,
      String logMessage) {
    log.info(logMessage);
    Map<String, String> extraParams = new HashMap<>();
    for (Map.Entry<String, Object> entry : additionalVars.entrySet()) {
      if (entry.getValue() instanceof String) {
        extraParams.put(entry.getKey(), (String) entry.getValue());
      }
    }
    processInstanceService.setVariablesToProcessInstance(processInstanceId, additionalVars);
    handleCallAPIEndUserTask(processInstanceId, issueKey, extraParams);
  }

  private void handleNullWorkingType(
      String issueId, String issueStatus, Map<String, Object> variables) {
    startTriggerProcessInstance(
        dayoffConfig.getProcessDefinitionId(), issueId, issueStatus, variables);
  }

  private void startTriggerProcessInstance(
      String processDefinitionId, String issueId, String webhookEvent, Map variablesInput) {
    processInstanceService.startProcessInstanceForDayoffProcess(
        processDefinitionId, issueId, webhookEvent, variablesInput);
  }

  private void handleCallAPIEndUserTask(
      String processInstanceID, String issueKey, Map<String, String> extraParams) {
    Response response =
        restClient.callGetTaskIdApi(processInstanceID, issueKey, "SHR_USER_TASK", extraParams);
    if (response.getStatus() == Response.STATUS_SUCCESS) {
      log.info("Successfully fetched and completed task: {}", response.getResult());
    } else {
      log.warn("Failed to fetch task: {}", response.getMessage());
    }
  }

  private String getVariableValue(Map<String, Object> variables, String key, String defaultValue) {
    try {
      return Objects.toString(variables.get(key), defaultValue);
    } catch (Exception e) {
      log.error("Error retrieving key {} from variables: {}", key, e.getMessage());
      return defaultValue;
    }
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
}
