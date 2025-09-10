package com.sonet.bpm.service;

import com.sonet.bpm.client.RestClient;
import com.sonet.bpm.config.CamundaConfig;
import com.sonet.bpm.dto.Response;
import com.sonet.bpm.model.SoarProcess;
import com.sonet.bpm.repository.SoarProcessRepository;
import java.util.*;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Slf4j
@Service
public class SoarService {
  private final ProcessInstanceService processInstanceService;
  private final ConfigurationService configurationService;
  private final RestClient restClient;
  private final IssueProcessInstanceService issueProcessInstanceService;
  private final CamundaConfig camundaConfig;
  private final SoarProcessRepository soarProcessRepository;

  public Map<String, Object> processBusinessForSoarProcess(Map<String, Object> variables) {
    log.info("start processBusinessForSoarProcess with variables: {}", variables);
    String eventCode = (String) variables.get("event_code");
    log.info("event_code value: {}", eventCode);
    String processDefinitionId = "soar-alert-triage";
    List<Map<String, Object>> subEvents = (List<Map<String, Object>>) variables.get("sub_events");
    //        if (subEvents != null) {
    //            subEvents.stream().filter(sub -> "resolution_code".equalsIgnoreCase((String)
    // sub.get("field"))).findFirst().ifPresent(sub -> {
    //                Object newValue = sub.get("new_value");
    //                if (newValue != null) {
    //                    variables.put("catalog_resolution_code", newValue);
    //                    log.info("Added catalog_resolution_code to variables with value: {}",
    // newValue);
    //                }
    //            });
    //        }
    String resolutionCode = "";
    if (subEvents != null) {
      subEvents.stream()
          .filter(sub -> "resolution_code".equalsIgnoreCase((String) sub.get("field")))
          .findFirst()
          .ifPresent(
              sub -> {
                Object newValue = sub.get("new_value");
                if (newValue != null) {
                  variables.put("catalog_resolution_code", newValue);
                  log.info("Added catalog_resolution_code to variables with value: {}", newValue);
                }
              });

      resolutionCode =
          subEvents.stream()
              .filter(sub -> "resolution_code".equalsIgnoreCase((String) sub.get("field")))
              .map(sub -> String.valueOf(sub.get("new_value")))
              .findFirst()
              .orElse("")
              .toUpperCase();
    }
    if (camundaConfig.isStartProcessEvent(eventCode)) {
      log.info("Triggering Camunda start process for event: {}", eventCode);
      processInstanceService.startProcessInstanceForSoarProcess(processDefinitionId, variables);
    } else if (camundaConfig.isSendEventMessage(eventCode)) {
      log.info("Sending event message for event: {}", eventCode);
      Map<String, Object> caseInfo = (Map<String, Object>) variables.get("case_info");
      String caseId = caseInfo != null ? String.valueOf(caseInfo.get("case_id")) : "";
      if (caseId == "") {
        log.error("case_id not found in variables");
      } else {
        log.info("Found case_id: {}", caseId);
      }
      Map<String, Object> caseResponse = (Map<String, Object>) variables.get("case_response");
      String departmentCode =
          caseResponse != null ? String.valueOf(caseResponse.get("department_code")) : "";
      //            String correlationKey = buildCorrelationKey("ALERT_TRIAGE",
      // caseId.concat("_").concat(departmentCode.toLowerCase()));
      String correlationKey;
      if ("H".equals(resolutionCode) || "HT".equals(resolutionCode)) {
        correlationKey = buildCorrelationKey("CASE_UPDATED_CLOSED", caseId);
        log.info(
            "Using alternative correlationKey for resolution code {}: {}",
            resolutionCode,
            correlationKey);
        processInstanceService.sendEventMessage("CaseClosed", correlationKey, variables);
        return Collections.emptyMap();

      } else {
        correlationKey =
            buildCorrelationKey(
                "ALERT_TRIAGE", caseId.concat("_").concat(departmentCode.toLowerCase()));
        log.info("Using standard correlationKey: {}", correlationKey);
      }
      camundaConfig.getSendEventMessage().stream()
          .filter(msg -> msg.getEvent() != null && msg.getEvent().equalsIgnoreCase(eventCode))
          .findFirst()
          .ifPresent(
              msg -> {
                String messageName = msg.getMessageName();
                if (messageName != null && !messageName.isBlank()) {
                  log.info("Sending message: {} for event: {}", messageName, eventCode);
                  processInstanceService.sendEventMessage(messageName, correlationKey, variables);
                } else {
                  log.error("No messageName found for event: {}", eventCode);
                }
              });
    }
    //        else if (camundaConfig.isEndUserTask(eventCode)) {
    //            log.info("Ending user task for event: {}", eventCode);
    //            processInstanceService.completeUserTask(eventCode, variables);
    //        } else {
    //            log.warn("No matching Camunda action for event: {}", eventCode);
    //        }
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

  private void startTriggerProcessInstance(
      String processDefinitionId, String issueId, String webhookEvent, Map variablesInput) {
    processInstanceService.startProcessInstanceForDayoffProcess(
        processDefinitionId, issueId, webhookEvent, variablesInput);
  }

  private void handleCallAPIEndUserTask(
      String processInstanceID, String issueKey, Map<String, String> extraParams) {
    Response response =
        restClient.callGetTaskIdApi(processInstanceID, issueKey, "SOAR_USER_TASK", extraParams);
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

  private String buildCorrelationKey(String prefix, String key) {
    return prefix + "_" + key;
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

  public void saveSoarProcess(SoarProcess process) {
    soarProcessRepository.save(process);
    log.info("Saved SoarProcess with caseId: {}", process.getCaseId());
  }

  public List<SoarProcess> getProcessesByCaseId(String caseId) {
    return soarProcessRepository.findByCaseIdOrderByCreatedAtAsc(caseId);
  }
}
