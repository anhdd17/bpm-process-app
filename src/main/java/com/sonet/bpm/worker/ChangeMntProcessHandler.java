package com.sonet.bpm.worker;

import com.sonet.bpm.config.CommonVariables;
import com.sonet.bpm.dto.ApproverResult;
import com.sonet.bpm.util.JsonUtil;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ChangeMntProcessHandler {
  @JobWorker(type = "aggregateResults")
  public void handleAggregateResults(final JobClient client, final ActivatedJob job) {
    log.info("Handling aggregate results for process instance {}", job.getProcessInstanceKey());
    Map<String, Object> variables = job.getVariablesAsMap();
    log.info("Handling aggregate results for variables {}", variables);
    String assignee = String.valueOf(variables.get(CommonVariables.JIRA_ASSIGNEE_APPROVE_NAME));
    String approveNote = String.valueOf(variables.get(CommonVariables.JIRA_APPROVAL_NOTE));
    String approveStatus = String.valueOf(variables.get(CommonVariables.JIRA_ISSUE_STATUS));
    String approveStatusTimeout = (String) variables.get(CommonVariables.JIRA_ISSUE_STATUS_TIMEOUT);
    if (approveStatusTimeout != null) {
      approveStatus = approveStatusTimeout;
      log.info("Change approveStatus to timeout");
    }
    log.info("approveStatus after check: {}", approveStatus);
    List<ApproverResult> approverResults =
        JsonUtil.convertApprovalObjectToArray(
            String.valueOf(variables.get(CommonVariables.JIRA_APPROVAL_RESULT)));
    for (ApproverResult result : approverResults) {
      log.info(
          "approverResults list element: {} {}", result.getAssignee(), result.getApproveStatus());
    }
    log.info("ArrayList has total elements: {}", approverResults.size());
    // Create a new approver result and add it to the list
    log.info("Starting add cabs to this list {} {} {} ", assignee, approveNote, approveStatus);
    ApproverResult approverResult =
        ApproverResult.builder()
            .assignee(assignee)
            .approveNote(approveNote)
            .approveStatus(approveStatus)
            .build();
    approverResults.add(approverResult);
    log.info("ArrayList after add has total elements: {}", approverResults.size());

    // Calculate approval results
    long totalApproved =
        approverResults.stream()
            .filter(
                t -> {
                  boolean isApproved = "Approve".equalsIgnoreCase(t.getApproveStatus());
                  log.info(
                      "Checking approveStatus={} for totalApproved -> {}",
                      t.getApproveStatus(),
                      isApproved);
                  return isApproved;
                })
            .count();

    long totalRejected =
        approverResults.stream()
            .filter(
                t -> {
                  boolean isRejected = "Cancel".equalsIgnoreCase(t.getApproveStatus());
                  log.info(
                      "Checking approveStatus={} for totalRejected -> {}",
                      t.getApproveStatus(),
                      isRejected);
                  return isRejected;
                })
            .count();

    long totalTimeout =
        approverResults.stream()
            .filter(
                t -> {
                  boolean isTimeout = "Timeout".equalsIgnoreCase(t.getApproveStatus());
                  log.info(
                      "Checking approveStatus={} for totalTimeout -> {}",
                      t.getApproveStatus(),
                      isTimeout);
                  return isTimeout;
                })
            .count();

    // Prepare return variables
    Map<String, Object> variablesReturn = new HashMap<>();
    variablesReturn.put(CommonVariables.JIRA_APPROVAL_RESULT_NOK, totalRejected);
    variablesReturn.put(CommonVariables.JIRA_APPROVAL_RESULT_OK, totalApproved);
    variablesReturn.put(CommonVariables.JIRA_APPROVAL_TIMEOUT, totalTimeout);
    variablesReturn.put(
        CommonVariables.JIRA_APPROVAL_RESULT, JsonUtil.convertObjectToString(approverResults));
    // Complete the job and return results to the process instance
    client
        .newCompleteCommand(job.getKey())
        .variables(variablesReturn) // Send the updated results to process variables
        .send()
        .join();
  }
}
