package com.sonet.bpm.service;

import com.sonet.bpm.client.CamundaRestClient;
import com.sonet.bpm.config.CommonVariables;
import com.sonet.bpm.config.JiraConfig;
import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.response.ProcessInstanceEvent;
import io.camunda.zeebe.client.api.response.PublishMessageResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ProcessInstanceService {
  private final ZeebeClient zeebe;
  private final ConfigurationService configurationService;
  private CamundaRestClient camundaRestClient;
  @Autowired private JiraService jiraService;
  @Autowired private IssueProcessInstanceService issueProcessInstanceService;
  @Autowired private JiraConfig jiraConfig;

  @Autowired
  public ProcessInstanceService(
      ZeebeClient zeebe,
      ConfigurationService configurationService,
      CamundaRestClient camundaRestClient) {
    this.zeebe = zeebe;
    this.configurationService = configurationService;
    this.camundaRestClient = camundaRestClient;
  }

  public void startProcessInstance(
      String processDefinitionId,
      String issueId,
      String parentIssueId,
      String issueStatus,
      String workingType,
      Map<String, Object> variables) {
    log.info("Starting process with variables: " + variables + " parentIssueId: " + parentIssueId);
    String issueKey = (String) variables.get(CommonVariables.ISSUE_KEY);
    String projectKey = (String) variables.get(CommonVariables.JIRA_PROJECT_ID);
    if (!configurationService.isValidIssueEvent(workingType, issueStatus)) {
      log.warn(
          "Issue status '{}' is not valid for working type '{}'. Process will not start.",
          issueStatus,
          workingType);
      return;
    }
    log.info("issueKey here: +++++++++++" + issueKey);
    try {
      if (camundaRestClient.checkIssueKeyExists(issueKey)) {
        log.info("Process instance with issueKey already exists, skipping start.");
        return;
      }
    } catch (IOException e) {
      log.error("Error checking issueKey existence: " + issueKey, e);
      return;
    }
    variables.put(CommonVariables.PROCESS_INSTANCE_CLIENT_ID, parentIssueId);
    variables.put(CommonVariables.ISSUE_ID, issueId);
    variables.put(
        CommonVariables.JIRA_APPROVAL_RESULT,
        "[{\"assignee\":\"null\",\"approveStatus\":\"null\",\"approveNote\":\"null\"}]");
    ProcessInstanceEvent processInstanceEvent =
        zeebe
            .newCreateInstanceCommand()
            .bpmnProcessId(processDefinitionId)
            .latestVersion()
            .variables(variables)
            .send()
            .join();
    // Lấy Process Instance ID từ phản hồi
    long processInstanceId = processInstanceEvent.getProcessInstanceKey();
    log.info("Process Instance ID: {}", processInstanceId);
    //    return String.valueOf(processInstanceClientId);
    issueProcessInstanceService.saveIssueInfo(
        issueKey, projectKey, issueStatus, processInstanceId, variables);
  }

  public void sendEventMessage(
      String messageName, String correlationKey, Map<String, Object> variables) {
    log.info(
        "Starting send event message with variables: "
            + variables
            + "\ncorrelation key: "
            + correlationKey);
    zeebe
        .newPublishMessageCommand()
        .messageName(messageName) // Tên message trong BPMN
        .correlationKey(correlationKey) // Giá trị correlation key
        .variables(variables) // Biến kèm theo (nếu cần)
        .send()
        .join();
  }

  public void triggerMessageStartEvent(String messageName, Map<String, Object> variables) {
    // Publish message
    PublishMessageResponse response =
        zeebe
            .newPublishMessageCommand()
            .messageName(messageName)
            .withoutCorrelationKey()
            .variables(variables)
            .send()
            .join();
    log.info("Message sent! MessageKey: " + response.getMessageKey());
  }

  //    public void startProcessInstanceVer2(
  //            String processDefinitionId,
  //            String issueId,
  //            String webhookEvent,
  //            Map<String, Object> variables) {
  //        String issueKey = (String) variables.get(CommonVariables.ISSUE_KEY);
  //        log.info("issueKey here: +++++++++++" + issueKey);
  //        try {
  //            if (!webhookEvent.equalsIgnoreCase("jira:issue_updated")) return;
  //            if (camundaRestClient.checkIssueKeyExists(issueKey, processDefinitionId)) {
  //                log.info("Process instance with issueKey already exists, skipping start.");
  //                return;
  //            }
  //        } catch (IOException e) {
  //            log.error("Error checking issueKey existence: " + issueKey, e);
  //            return;
  //        }
  //        variables.put(CommonVariables.ISSUE_ID, issueId);
  //        ProcessInstanceEvent processInstanceEvent =
  //                zeebe
  //                        .newCreateInstanceCommand()
  //                        .bpmnProcessId(processDefinitionId)
  //                        .latestVersion()
  //                        .variables(variables)
  //                        .send()
  //                        .join();
  //        // Lấy Process Instance ID từ phản hồi
  //        long processInstanceId = processInstanceEvent.getProcessInstanceKey();
  //        System.out.println("Process Instance ID: " + processInstanceId);
  //        //    return String.valueOf(processInstanceClientId);
  //    }

  public void startProcessInstance(
      String processDefinitionId, String issueId, Map<String, Object> variables) {
    log.info("Value of key to check exist in any process instance or not: " + issueId);
    try {
      if (camundaRestClient.checkIssueKeyExists(issueId, processDefinitionId)) {
        log.info("Process instance with issueKey already exists, skipping start.");
        return;
      }
    } catch (IOException e) {
      log.error("Error checking issueKey existence: " + issueId, e);
      return;
    }
    variables.put("issueKey", issueId);

    ProcessInstanceEvent processInstanceEvent =
        zeebe
            .newCreateInstanceCommand()
            .bpmnProcessId(processDefinitionId)
            .latestVersion()
            .variables(variables)
            .send()
            .join();
    // Lấy Process Instance ID từ phản hồi
    //    String processInstanceKey = String.valueOf(processInstanceEvent.getProcessInstanceKey());
    //    variables.put("processInstanceKey2", processInstanceKey);
    long processInstanceId = processInstanceEvent.getProcessInstanceKey();
    Map<String, Object> extraVars = new HashMap<>();
    extraVars.put("processInstanceKey", String.valueOf(processInstanceId));
    zeebe.newSetVariablesCommand(processInstanceId).variables(extraVars).local(false).send().join();
  }

  public void startProcessInstanceForDayoffProcess(
      String processDefinitionId,
      String issueId,
      String webhookEvent,
      Map<String, Object> variables) {
    String issueKey = (String) variables.get(CommonVariables.ISSUE_KEY);
    String projectKey = (String) variables.get(CommonVariables.JIRA_PROJECT_ID);
    String issueStatus = (String) variables.get(CommonVariables.JIRA_ISSUE_STATUS);
    log.info("issueKey here: +++++++++++" + issueKey);
    try {
      if (webhookEvent.equalsIgnoreCase("jira:issue_updated")) return;
      if (camundaRestClient.checkIssueKeyExists(issueKey, processDefinitionId)) {
        log.info("Process instance with issueKey already exists, skipping start.");
        return;
      }
    } catch (IOException e) {
      log.error("Error checking issueKey existence: " + issueKey, e);
      throw new RuntimeException("Error checking issueKey existence   ", e);
    }
    if (variables.containsKey("requester_dayoff")) {
      variables.remove("requester");
      Object requesterDayoff = variables.remove("requester_dayoff");
      variables.put("requester", requesterDayoff);
    }
    variables.put(CommonVariables.ISSUE_ID, issueId);
    ProcessInstanceEvent processInstanceEvent =
        zeebe
            .newCreateInstanceCommand()
            .bpmnProcessId(processDefinitionId)
            .latestVersion()
            .variables(variables)
            .send()
            .join();

    // Lấy Process Instance ID từ phản hồi
    long processInstanceId = processInstanceEvent.getProcessInstanceKey();
    jiraService.updateIssueTextCustomField(
        issueKey, jiraConfig.getFields().getProcessInstanceID(), String.valueOf(processInstanceId));
    System.out.println("Process Instance ID: " + processInstanceId);
    //    return String.valueOf(processInstanceClientId);
    Map<String, Object> extraVars = new HashMap<>();
    extraVars.put("processInstanceId", processInstanceId);
    issueProcessInstanceService.saveIssueInfo(
        issueKey, projectKey, issueStatus, processInstanceId, variables);

    zeebe.newSetVariablesCommand(processInstanceId).variables(extraVars).local(false).send().join();
  }

  public void setVariablesToProcessInstance(
      String processInstanceId, Map<String, Object> variables) {
    log.info(
        "Setting variables for processInstanceId: {} with data: {}", processInstanceId, variables);
    try {
      long processInstanceKey = Long.parseLong(processInstanceId);
      zeebe
          .newSetVariablesCommand(processInstanceKey)
          .variables(variables)
          .local(false)
          .send()
          .join();
      log.info("Successfully set variables for process instance: {}", processInstanceId);
    } catch (NumberFormatException e) {
      log.error("Invalid processInstanceId format: " + processInstanceId, e);
      throw new RuntimeException("Invalid processInstanceId format: " + processInstanceId, e);

    } catch (Exception e) {
      log.error("Error setting variables for process instance: " + processInstanceId, e);
      throw new RuntimeException(
          "Failed to set variables for process instance: " + processInstanceId, e);
    }
  }

  public void setVariablesToProcessInstanceInSubprocess(
      String processInstanceId, Map<String, Object> variables) {
    log.info(
        "Setting variables for processInstanceId to save in subprocess: {} with data: {}",
        processInstanceId,
        variables);
    try {
      long processInstanceKey = Long.parseLong(processInstanceId);
      zeebe
          .newSetVariablesCommand(processInstanceKey)
          .variables(variables)
          .local(true)
          .send()
          .join();
      log.info(
          "Successfully set variables for process instance in subprocess: {}", processInstanceId);
    } catch (NumberFormatException e) {
      log.error("Invalid processInstanceId format in subprocess: " + processInstanceId, e);
    } catch (Exception e) {
      log.error(
          "Error setting variables for process instance in subprocess: " + processInstanceId, e);
    }
  }

  //  public void cancelProcessInstance(String processInstanceKey) {
  //    log.info("Requesting cancel for process instance: {}", processInstanceKey);
  //    try {
  //      camundaRestClient.cancelProcessInstance(Long.parseLong(processInstanceKey));

  /// /      log.info("Successfully cancelled process instance: {}", processInstanceKey);
  //
  //      // cập nhật DB hoặc thực hiện xử lý khác sau khi cancel:
  //      // issueProcessInstanceService.markAsCancelled(processInstanceKey);
  //    } catch (IOException e) {
  //      log.error("Error cancelling process instance: {}", processInstanceKey, e);
  //    }
  //  }
  public void cancelProcessInstance(String processInstanceKey) {
    try {
      // Gửi yêu cầu hủy bỏ process instance
      zeebe.newCancelInstanceCommand(Long.parseLong(processInstanceKey)).send().join();
      log.info("Process instance {} has been cancelled.", processInstanceKey);
    } catch (Exception e) {
      log.error("Failed to cancel process instance: {}", processInstanceKey);
      e.printStackTrace();
    }
  }

  public void startProcessInstanceForSoarProcess(
      String processDefinitionId, Map<String, Object> variables) {
    //    variables.put(CommonVariables.ISSUE_ID, issueId);
    ProcessInstanceEvent processInstanceEvent =
        zeebe
            .newCreateInstanceCommand()
            .bpmnProcessId(processDefinitionId)
            .latestVersion()
            .variables(variables)
            .send()
            .join();
    // Lấy Process Instance ID từ phản hồi
    long processInstanceId = processInstanceEvent.getProcessInstanceKey();
    System.out.println("Process Instance ID: " + processInstanceId);
    Map<String, Object> extraVars = new HashMap<>();
    extraVars.put("processInstanceId", processInstanceId);
    extraVars.put("variableFromHook", variables);
    zeebe.newSetVariablesCommand(processInstanceId).variables(extraVars).local(false).send().join();
  }
}
