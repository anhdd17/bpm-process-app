package com.sonet.bpm.service;

import com.sonet.bpm.dto.jira.ChangelogDto;
import com.sonet.bpm.dto.jira.ItemsDto;
import com.sonet.bpm.dto.jira.JiraWebhookPayload;
import com.sonet.bpm.model.BpmUserTask;
import com.sonet.bpm.util.RetryUtils;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class JiraWorkManagementService {
  @Autowired ProcessInstanceService processInstanceService;
  @Autowired UserTaskService userTaskService;
  @Autowired BpmUserTaskService bpmUserTaskService;
  @Autowired RetryUtils retryUtils;

  @Value("${ASSIGNEE_PM_NAME:panda}")
  private String assigneePM;

  private static final String MESSAGE_START_EVENT_PRDV = "MES_QLCV_START";
  private static final String STATUS_DONE = "Approved";
  private static final String STATUS_CANCEL = "Declined";
  private static final String STATUS_IN_PROGRESS = "In Progress";
  private static final String STATUS_TO_DO = "To Do";

  public void processStoryTriggerFromJiraHook(
      JiraWebhookPayload jiraWebhookPayload, HashMap<String, Object> payload) {
    String webhookName = jiraWebhookPayload.getWebhookEvent();
    String issueTypeName = jiraWebhookPayload.getIssue().getFields().getIssuetype().getName();
    String targetTaskId = jiraWebhookPayload.getIssue().getKey();
    String assignee = jiraWebhookPayload.getIssue().getFields().getAssignee().getName();
    ItemsDto statusItem =
        Optional.ofNullable(jiraWebhookPayload.getChangelog())
            .map(ChangelogDto::getItems)
            .orElse(Collections.emptyList())
            .stream()
            .filter(item -> "status".equals(item.getField()))
            .findFirst()
            .orElse(null);
    List<BpmUserTask> bpmUserTaskOptionalList =
        bpmUserTaskService.findByUserTaskKeyFilter(targetTaskId);
    if (statusItem != null
        && STATUS_TO_DO.equalsIgnoreCase(statusItem.getFromString())
        && STATUS_IN_PROGRESS.equalsIgnoreCase(statusItem.getToString())
        && issueTypeName.equalsIgnoreCase("Epic")
        && bpmUserTaskOptionalList.isEmpty()) {
      log.info("Epic with key {} does not exist in DB -> start process instance", targetTaskId);
      processInstanceService.startProcessInstance(
          "Process_phan_ra_dau_viec", targetTaskId, payload);
    } else if (statusItem != null
        && (STATUS_DONE.equalsIgnoreCase(statusItem.getToString())
            || STATUS_CANCEL.equalsIgnoreCase(statusItem.getToString())
                && assigneePM.equalsIgnoreCase(assignee))
        && issueTypeName.equalsIgnoreCase("Task")) {
      TaskCompletionResult result = TaskCompletionResult.fromStatus(statusItem.getToString());
      if (result != TaskCompletionResult.UNKNOWN) {
        completeTaskWithResult(targetTaskId, result);
      } else {
        log.info(
            "Status change to '{}' is not a handled completion event.", statusItem.getToString());
      }
    }
  }

  public enum TaskCompletionResult {
    OK("True"),
    NOT_OK("False"),
    UNKNOWN("");

    private final String value;

    TaskCompletionResult(String value) {
      this.value = value;
    }

    public String getValue() {
      return value;
    }

    public static TaskCompletionResult fromStatus(String status) {
      if (status.equalsIgnoreCase(STATUS_DONE)) {
        return OK;
      } else if (status.equalsIgnoreCase(STATUS_CANCEL)) {
        return NOT_OK;
      }
      return UNKNOWN;
    }
  }

  private void completeTaskWithResult(String targetTaskId, TaskCompletionResult result) {
    Optional<BpmUserTask> bpmUserTaskOptional =
        bpmUserTaskService.findTaskByTargetTaskIdAndStatus(targetTaskId);

    bpmUserTaskOptional.ifPresentOrElse(
        task -> {
          log.info(
              "Found task with targetTaskId {}, completing it with result: {}",
              task.getTargetTaskId(),
              result.getValue());

          Map<String, String> extraParams = new HashMap<>();
          extraParams.put("decompositionResult", result.getValue());
          HashMap<String, String> paramsSearch = new HashMap<>();
          paramsSearch.put("userTaskIdInDb", String.valueOf(task.getAutoId()));
          //          userTaskService.completeUserTask(
          //              task.getProcessInstanceKey(),
          //              task.getUserTaskDefinitionId(),
          //              "QLCV",
          //              extraParams,
          //              false);
          userTaskService.completeUserTaskV2(
              task.getProcessInstanceKey(),
              task.getUserTaskDefinitionId(),
              "QLCV",
              paramsSearch,
              extraParams,
              false);
        },
        () -> {
          log.warn("Could not find a user task with targetTaskId: {}", targetTaskId);
        });
  }

  private String getInwardIssueKeyFromPayload(Map<String, Object> payload) {
    List<Map<String, Object>> issueLinks =
        Optional.ofNullable(payload)
            .map(p -> (Map<String, Object>) p.get("issue"))
            .map(issue -> (Map<String, Object>) issue.get("fields"))
            .map(fields -> (List<Map<String, Object>>) fields.get("issuelinks"))
            .orElse(Collections.emptyList());

    return issueLinks.stream()
        .filter(
            link -> {
              Object typeObj = link.get("type");
              if (!(typeObj instanceof Map)) return false;
              Map<String, Object> typeMap = (Map<String, Object>) typeObj;
              return "Problem/Incident".equals(typeMap.get("name"))
                  && "is caused by".equals(typeMap.get("inward"));
            })
        .findFirst()
        .map(link -> (Map<String, Object>) link.get("inwardIssue"))
        .map(inwardIssue -> (String) inwardIssue.get("key"))
        .orElse(null);
  }
}
