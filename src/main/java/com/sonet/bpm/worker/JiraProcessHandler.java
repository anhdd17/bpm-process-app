package com.sonet.bpm.worker;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.common.enums.UserTaskStatus;
import com.sonet.bpm.config.AssigneeConfig;
import com.sonet.bpm.config.CommonVariables;
import com.sonet.bpm.dto.JiraIssues;
import com.sonet.bpm.exception.JiraApiException;
import com.sonet.bpm.model.BpmUserTask;
import com.sonet.bpm.service.BpmUserTaskService;
import com.sonet.bpm.service.JiraService;
import com.sonet.bpm.util.JsonUtil;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class JiraProcessHandler {
  @Autowired JiraService jiraService;
  @Autowired JsonUtil jsonUtil;
  @Autowired BpmUserTaskService bpmUserTaskService;

  private String processGetAssigneeFromConfig(
      String workCode, List<AssigneeConfig> assigneeConfigList) {

    if (assigneeConfigList == null || assigneeConfigList.isEmpty()) {
      log.warn("Assignee configuration list is empty.");
      return null;
    }

    return assigneeConfigList.stream()
        .filter(config -> workCode.equals(config.getWorkCode()))
        .map(AssigneeConfig::getAssignee)
        .findFirst()
        .orElse(null);
  }

  @JobWorker(type = "createJiraTask")
  public void createJiraTask(final JobClient client, final ActivatedJob job) {

    System.out.println("Check Case History Task Started");
    final Map<String, Object> variables = job.getVariablesAsMap();
    log.trace("process variables {}", variables);
    String workCode = String.valueOf(variables.get(CommonVariables.JIRA_WORK_STEP));
    String taskTitle = String.valueOf(variables.get(CommonVariables.JIRA_TASK_TITLE));
    String description = String.valueOf(variables.get(CommonVariables.JIRA_DESCRIPTION));
    String processInstanceId =
        String.valueOf(variables.get(CommonVariables.PROCESS_INSTANCE_CLIENT_ID));
    String issueId = String.valueOf(variables.get(CommonVariables.ISSUE_ID));
    String jiraTaskKey = String.valueOf(variables.get(CommonVariables.ISSUE_KEY));
    List<Map> assigneeConfiguration =
        (List<Map>) variables.get(CommonVariables.JIRA_ASSIGNEE_CONFIGURATION);
    List<AssigneeConfig> arrAssigneeConfig = JsonUtil.convertObjectToArray(assigneeConfiguration);
    log.info("doing create jira task and get the results.");
    // get assignee from config
    String assignee = processGetAssigneeFromConfig(workCode, arrAssigneeConfig);
    // createJiraTask if have error then throw exception
    String jiraCreatedKey =
        jiraService.createSubTask(
            JiraIssues.builder()
                .summary(taskTitle)
                .description(description) // Thêm giá trị cho status
                .parentIssueKey(issueId)
                .assignee(assignee)
                .workCode(workCode)
                .processsInstanceId(String.valueOf(job.getProcessInstanceKey()))
                .issueKey(jiraTaskKey)
                .build());
    // Tạo process variables mới
    Map<String, Object> variablesReturn = new HashMap<>();
    variablesReturn.put(workCode.toLowerCase() + "JiraTaskId", jiraCreatedKey);
    variablesReturn.put("jiraTaskKey", jiraCreatedKey);
    client.newCompleteCommand(job.getKey()).variables(variablesReturn).send().join();
    System.out.println("Check Case History Task Completed");
  }

  @JobWorker(type = "createJiraTaskForManager")
  public void createJiraTaskForManager(final JobClient client, final ActivatedJob job) {
    log.info("Handling createJiraTask {}", job.getProcessInstanceKey());

    // Lấy biến từ process instance
    Map<String, Object> variables = job.getVariablesAsMap();
    log.trace("Process variables: {}", variables);
    //    ChangeMntProcessHandler.clearApproverResults(
    //        String.valueOf(variables.get(CommonVariables.PROCESS_INSTANCE_CLIENT_ID)));
    String workCode = String.valueOf(variables.get(CommonVariables.JIRA_WORK_STEP));
    String taskTitle = String.valueOf(variables.get(CommonVariables.JIRA_TASK_TITLE));
    String description = String.valueOf(variables.get(CommonVariables.JIRA_DESCRIPTION));
    String approvalResult = String.valueOf(variables.get(CommonVariables.JIRA_APPROVAL_RESULT));
    String jiraTaskKey = String.valueOf(variables.get(CommonVariables.ISSUE_KEY));

    String approvedText = "Không có";
    String rejectedText = "Không có";
    String timeoutText = "Không có";
    String reasonText = "Không có lý do";

    try {
      if (approvalResult != null && !approvalResult.isEmpty()) {
        ObjectMapper objectMapper = new ObjectMapper();
        List<JsonNode> approvals =
            objectMapper.readValue(approvalResult, new TypeReference<List<JsonNode>>() {});

        String approved =
            approvals.stream()
                .filter(a -> "Approve".equals(a.get("approveStatus").asText()))
                .map(a -> a.get("assignee").asText())
                .collect(Collectors.joining(", "));

        String rejected =
            approvals.stream()
                .filter(a -> "Cancel".equals(a.get("approveStatus").asText()))
                .map(a -> a.get("assignee").asText())
                .collect(Collectors.joining(", "));

        String timeout =
            approvals.stream()
                .filter(a -> "Timeout".equals(a.get("approveStatus").asText()))
                .map(a -> a.get("assignee").asText())
                .collect(Collectors.joining(", "));

        String reason =
            approvals.stream()
                .map(a -> a.get("approveNote").asText())
                .filter(note -> !"null".equals(note))
                .collect(Collectors.joining(", "));

        approvedText = approved.isEmpty() ? "Không có" : approved;
        rejectedText = rejected.isEmpty() ? "Không có" : rejected;
        timeoutText = timeout.isEmpty() ? "Không có" : timeout;
        reasonText = reason.isEmpty() ? "Không có lý do" : reason;
      }
    } catch (Exception e) {
      log.error("Lỗi xử lý JSON: {}", e.getMessage(), e);
    }

    String result =
        String.format(
            "Người đồng ý: %s, người không đồng ý: %s, người không phản hồi: %s, lý do: %s",
            approvedText, rejectedText, timeoutText, reasonText);
    log.info(result);

    String issueId = String.valueOf(variables.get(CommonVariables.ISSUE_ID));
    List<Map> assigneeConfiguration =
        (List<Map>) variables.get(CommonVariables.JIRA_ASSIGNEE_CONFIGURATION);
    List<AssigneeConfig> arrAssigneeConfig = JsonUtil.convertObjectToArray(assigneeConfiguration);

    log.info("Creating Jira task and retrieving results.");

    // Lấy assignee từ config
    String assignee = processGetAssigneeFromConfig(workCode, arrAssigneeConfig);

    // Tạo Jira Task
    String jiraCreatedKey =
        jiraService.createSubTask(
            JiraIssues.builder()
                .summary(taskTitle)
                .description(description + " | " + result) // Thêm kết quả vào description
                .parentIssueKey(issueId)
                .assignee(assignee)
                .workCode(workCode)
                .issueKey(jiraTaskKey)
                .processsInstanceId(String.valueOf(job.getProcessInstanceKey()))
                .build());

    // Tạo process variables mới
    Map<String, Object> variablesReturn = new HashMap<>();
    variablesReturn.put(workCode.toLowerCase() + "JiraTaskId", jiraCreatedKey);
    variablesReturn.put("jiraTaskKey", jiraCreatedKey);
    client.newCompleteCommand(job.getKey()).variables(variablesReturn).send().join();
    System.out.println("Check Case History Task Completed");
  }

  @JobWorker(type = "createApprovalJiraTask")
  public void createApprovalJiraTask(final JobClient client, final ActivatedJob job) {

    log.info(
        "Handling createJiraTask for APPROVAL =============================== {}",
        job.getProcessInstanceKey());
    // get variables from process instances
    Map<String, Object> variables = job.getVariablesAsMap();
    log.trace("process variables {}", variables);
    String workCode = String.valueOf(variables.get(CommonVariables.JIRA_WORK_STEP));
    String taskTitle = String.valueOf(variables.get(CommonVariables.JIRA_TASK_TITLE));
    String processInstanceId =
        String.valueOf(variables.get(CommonVariables.PROCESS_INSTANCE_CLIENT_ID));
    String jiraTaskKey = String.valueOf(variables.get(CommonVariables.ISSUE_KEY));
    String issueId = String.valueOf(variables.get(CommonVariables.ISSUE_ID));
    String approver = String.valueOf(variables.get(CommonVariables.JIRA_ASSIGNEE_APPROVE_NAME));
    String description = String.valueOf(variables.get(CommonVariables.JIRA_DESCRIPTION));
    String jiraId =
        jiraService.createSubTask(
            JiraIssues.builder()
                .summary(taskTitle)
                .description(description) // Thêm giá trị cho status
                .parentIssueKey(issueId)
                .assignee(approver)
                .workCode(workCode)
                .issueKey(jiraTaskKey)
                .processsInstanceId(String.valueOf(job.getProcessInstanceKey()))
                .build());
    // Tạo process variables mới
    Map<String, Object> variablesReturn = new HashMap<>();
    variablesReturn.put(workCode.toLowerCase() + "JiraTaskId", jiraId);
    variablesReturn.put("JiraTaskKey", jiraId);
    client.newCompleteCommand(job.getKey()).variables(variablesReturn).send().join();
    System.out.println("Check Case History Task Completed");
  }

  @JobWorker(type = "createJiraTaskV2")
  public void createJiraTaskV2(final JobClient client, final ActivatedJob job) {
    log.info("Handling createJiraTaskV2 for process instance key: {}", job.getProcessInstanceKey());

    try {
      Map<String, Object> variables = job.getVariablesAsMap();
      String projectKey = (String) variables.get("projectKey");
      String summary = (String) variables.get("taskTitle");
      String description = (String) (variables.get("guidance"));
      String assigneeName = (String) (variables.get("assignee"));
      String linkedIssueKey = (String) variables.get("linkedIssueKey");
      String typeLinkIssue = (String) (variables.get("typeLinkIssue"));
      String priority = (String) (variables.get("priority"));
      // GỌI API JIRA ---
      String taskSearchKey =
          jiraService.createJiraTaskVer2(
              projectKey,
              summary,
              description,
              assigneeName,
              linkedIssueKey,
              typeLinkIssue,
              priority);
      //  LƯU VÀO DATABASE (CHỈ CHẠY KHI THÀNH CÔNG)
      log.info("Jira task created successfully with key: {}. Saving to DB.", taskSearchKey);
      String processInstanceKey = String.valueOf(job.getProcessInstanceKey());
      Map<String, Object> bpmUserTaskHashMap = (Map<String, Object>) variables.get("bpmUserTask");
      BpmUserTask bpmUserTask = jsonUtil.parse(bpmUserTaskHashMap, BpmUserTask.class);
      bpmUserTask.setProcessInstanceKey(processInstanceKey);
      bpmUserTask.setStatus(UserTaskStatus.CREATED);
      bpmUserTask.setTargetTaskId(taskSearchKey);
      bpmUserTask.setTaskKeyFilter(linkedIssueKey);
      Long userTaskIdInDb = bpmUserTaskService.savingBpmUserTask(bpmUserTask);
      log.info("Saved BpmUserTask to DB with ID: {}", userTaskIdInDb);
      Map<String, Object> variablesReturn = new HashMap<>();
      variablesReturn.put("userTaskIdInDb", String.valueOf(userTaskIdInDb));
      client.newCompleteCommand(job.getKey()).variables(variablesReturn).send().join();
      // HOÀN THÀNH JOB (CHỈ CHẠY KHI BƯỚC 1 & 2 THÀNH CÔNG) ---
      log.info("Job {} completed successfully.", job.getType());
    } catch (JiraApiException e) {
      String errorMessage = "Failed to create Jira task: " + e.getMessage();
      log.error("A recoverable error occurred in job '{}': {}", job.getType(), errorMessage, e);
      client
          .newFailCommand(job.getKey())
          .retries(0) // Không thử lại tự động
          .errorMessage(errorMessage)
          .send()
          .join();
    } catch (Exception e) {
      String errorMessage = "An unexpected error occurred: " + e.getMessage();
      log.error("An unrecoverable error occurred in job '{}': {}", job.getType(), errorMessage, e);
      client.newFailCommand(job.getKey()).retries(0).errorMessage(errorMessage).send().join();
    }
  }

  @JobWorker(type = "updateCountVariableTL")
  public void updateCountVariableTL(final JobClient client, final ActivatedJob job) {
    log.info("Handling updateCountVariableTL for process instance{}", job.getProcessInstanceKey());
    // get variables from process instances
    Map<String, Object> variables = job.getVariablesAsMap();
    Number currentCountTL = (Number) variables.getOrDefault("reviewCountTL", 0);
    int newReviewCountTL = currentCountTL.intValue() + 1;
    client
        .newCompleteCommand(job.getKey())
        .variables(Map.of("reviewCountTL", newReviewCountTL))
        .send()
        .join();
  }

  @JobWorker(type = "updateCountVariablePM")
  public void updateCountVariablePM(final JobClient client, final ActivatedJob job) {
    log.info("Handling updateCountVariablePM for process instance{}", job.getProcessInstanceKey());
    // get variables from process instances
    Map<String, Object> variables = job.getVariablesAsMap();
    Number currentCountPM = (Number) variables.getOrDefault("reviewCountPM", 0);
    int newReviewCountPM = currentCountPM.intValue() + 1;
    client
        .newCompleteCommand(job.getKey())
        .variables(Map.of("reviewCountPM", newReviewCountPM))
        .send()
        .join();
  }

  @JobWorker(type = "searchOpenEpics")
  public void searchOpenEpics(final JobClient client, final ActivatedJob job) {
    log.info("Handling searchOpenEpics for process instance key: {}", job.getProcessInstanceKey());
    try {
      Map<String, Object> variables = job.getVariablesAsMap();
      String projectKey = (String) variables.get("projectKey");
      String additionalJql = (String) variables.getOrDefault("additionalJql", "");
      if (projectKey == null || projectKey.isBlank()) {
        throw new IllegalArgumentException("Biến 'projectKey' là bắt buộc và không được để trống.");
      }
      StringBuilder jqlBuilder = new StringBuilder();
      jqlBuilder.append(
          String.format(
              "project = '%s' AND issuetype = Epic AND status = 'In Progress'", projectKey));
      if (!additionalJql.isBlank()) {
        jqlBuilder.append(" AND (").append(additionalJql).append(")");
      }
      String jql = jqlBuilder.toString();
      List<String> epicKeys = new ArrayList<>();
      JsonNode searchResult =
          jiraService.searchIssuesByJql(jql, List.of("key", "assignee"), 0, 200);

      //      List<EpicInfo> epicsWithAssignees = new ArrayList<>();
      JsonNode issuesNode = searchResult.path("issues");
      //      if (issuesNode.isArray()) {
      //        for (JsonNode issue : issuesNode) {
      //          String key = issue.path("key").asText();
      //          JsonNode assigneeNode = issue.path("fields").path("assignee");
      //          String assigneeName;
      //          if (assigneeNode.isNull() || assigneeNode.isMissingNode()) {
      //            assigneeName = "Unassigned";
      //          } else {
      //            assigneeName = assigneeNode.path("displayName").asText();
      //          }
      //          epicsWithAssignees.add(new EpicInfo(key, assigneeName));
      //        }
      //      }
      //      log.info("Tìm thấy {} Epic đang mở: {}", epicKeys.size(), epicKeys);
      client
          .newCompleteCommand(job.getKey())
          .variables(Map.of("epicOpened", issuesNode))
          .send()
          .join();
      log.info("Job {} hoàn thành thành công.", job.getType());
    } catch (IllegalArgumentException e) {
      String errorMessage = "Lỗi dữ liệu đầu vào không hợp lệ: " + e.getMessage();
      log.error("Lỗi không thể phục hồi trong job '{}': {}", job.getType(), errorMessage, e);
      client.newFailCommand(job.getKey()).retries(0).errorMessage(errorMessage).send().join();
    } catch (JiraApiException e) {
      String errorMessage = "Lỗi khi tìm kiếm issue trên Jira: " + e.getMessage();
      log.error("Lỗi có thể phục hồi trong job '{}': {}", job.getType(), errorMessage, e);
      client
          .newFailCommand(job.getKey())
          .retries(job.getRetries() - 1)
          .errorMessage(errorMessage)
          .send()
          .join();
    } catch (Exception e) {
      String errorMessage = "Đã xảy ra lỗi không mong muốn: " + e.getMessage();
      log.error("Lỗi không thể phục hồi trong job '{}': {}", job.getType(), errorMessage, e);
      client.newFailCommand(job.getKey()).retries(0).errorMessage(errorMessage).send().join();
    }
  }
}
