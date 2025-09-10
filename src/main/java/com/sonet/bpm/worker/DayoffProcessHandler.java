package com.sonet.bpm.worker;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sonet.bpm.config.CommonVariables;
import com.sonet.bpm.config.DayoffConfig;
import com.sonet.bpm.config.JiraConfig;
import com.sonet.bpm.dto.LeaveRequestData;
import com.sonet.bpm.model.IssueProcessInstance;
import com.sonet.bpm.service.*;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DayoffProcessHandler {
  @Autowired JiraService jiraService;
  @Autowired ProcessInstanceService processInstanceService;
  @Autowired private ExcelService excelService;
  @Autowired private MinioService minioService;
  @Autowired JiraConfig jiraConfig;
  @Autowired DayoffConfig dayoffConfig;
  @Autowired IssueProcessInstanceService issueProcessInstanceService;

  @JobWorker(type = "assignValueForCustomFieldApprover")
  public void assignValueForCustomFieldApprover(final JobClient client, final ActivatedJob job) {
    log.info(
        "Handling assignValueForCustomFieldApprover for process instance {}",
        job.getProcessInstanceKey());
    try {
      Map<String, Object> variables = job.getVariablesAsMap();
      log.info("Handling assignValueForCustomFieldApprover for variables {}", variables);
      String mapping_role = String.valueOf(variables.get("mapping_role"));
      String approver_name = String.valueOf(variables.get("approver_name"));
      String issueKey = String.valueOf(variables.get(CommonVariables.ISSUE_KEY));
      log.info("mapping_role approver_name after check: {} {}", mapping_role, approver_name);
      String needApprover = String.valueOf(variables.get("needApprover"));
      if (needApprover.equalsIgnoreCase("false")) {
        jiraService.updateIssueCustomFieldsGroupForAutoApprove(
            issueKey, mapping_role, approver_name);
        log.info("byPass OK");
        String approvalId = jiraService.getApprovalId(issueKey);
        jiraService.answerApproval(issueKey, approvalId);
      } else if (needApprover.equalsIgnoreCase("true")) {
        jiraService.updateIssueCustomFieldsGroupWithoutAutoApprove(
            issueKey, mapping_role, approver_name);
        log.info("no byPass");
      }
    } catch (Exception e) {
      throw new RuntimeException("Exception occurred in assignValueForCustomFieldApprover", e);
    }
  }

  @JobWorker(type = "saveDataToMinIo")
  public void saveDataToMinIo(final JobClient client, final ActivatedJob job) {
    log.info("Starting saveDataToMinIo worker");

    try {
      minioService.createBucketIfNotExists();

      Map<String, Object> variables = job.getVariablesAsMap();
      Object rawData = variables.get("dataSavingToExcel");
      ObjectMapper objectMapper = new ObjectMapper();
      LeaveRequestData data = objectMapper.convertValue(rawData, LeaveRequestData.class);
      List<LeaveRequestData> dataList = List.of(data);
      LocalDate today = LocalDate.now();
      DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");
      LocalDate effectiveMonth = (today.getDayOfMonth() < 16) ? today.minusMonths(1) : today;
      String monthlyFile = "nghi-phep-" + effectiveMonth.format(formatter) + ".xlsx";
      String allTimeFile = "nghi-phep-all.xlsx";
      for (String fileName : List.of(monthlyFile, allTimeFile)) {
        InputStream existingFile = null;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (InputStream stream = minioService.getObject(fileName)) {
          if (stream != null) {
            byte[] data_read = stream.readAllBytes();
            if (data_read.length > 0) {
              log.info("Đã tải tệp {} từ MinIO", fileName);
              existingFile = new ByteArrayInputStream(data_read); // Gán lại để tiếp tục dùng
            } else {
              existingFile = null;
              log.info("Tệp {} rỗng, sẽ tạo mới", fileName);
            }
          } else {
            log.info("Tệp {} không tồn tại, sẽ tạo mới", fileName);
            existingFile = null;
          }
        } catch (Exception e) {
          log.info("Không thể tải tệp {} từ MinIO, sẽ tạo mới", fileName);
          existingFile = null;
        }
        ByteArrayOutputStream updatedExcel =
            excelService.writeOrAppendToExcel(dataList, existingFile);
        minioService.upload(fileName, updatedExcel);
        log.info("Đã cập nhật file {}", fileName);
      }

      client.newCompleteCommand(job.getKey()).send().join();
      log.info("Completed saveDataToMinIo successfully");

    } catch (Exception e) {
      log.error("Failed to save data to MinIO", e);
      String errorMessage = e.getMessage() != null ? e.getMessage() : "Unknown error occurred";

      client.newFailCommand(job).retries(0).errorMessage(errorMessage).send();
    }
  }

  @JobWorker(type = "updateCustomfieldProcessInstanceId")
  public void updateCustomfieldProcessInstanceId(final JobClient client, final ActivatedJob job) {
    log.info("Handling updateCustomfieldProcessInstanceId {}", job.getProcessInstanceKey());
    Map<String, Object> variables = job.getVariablesAsMap();
    String jiraTaskKey = String.valueOf(variables.get(CommonVariables.ISSUE_KEY));
    jiraService.updateIssueTextCustomField(
        jiraTaskKey,
        jiraConfig.getFields().getProcessInstanceID(),
        String.valueOf(job.getProcessInstanceKey()));
  }

  @JobWorker(type = "setSLAVariablesForExcel")
  public void setSLAVariablesForExcel(final JobClient client, final ActivatedJob job) {
    log.info("Handling setSLAVariablesForExcel {}", job.getProcessInstanceKey());
    Map<String, Object> variables = job.getVariablesAsMap();
    String jiraTaskKey = String.valueOf(variables.get(CommonVariables.ISSUE_KEY));
    Map<String, Boolean> slaBreaches = jiraService.getSlaBreaches(jiraTaskKey);
    log.info("SLA Breaches: {}", slaBreaches);
    Map<String, Object> slaVariables = new HashMap<>();

    for (Map<String, String> slaEntry : dayoffConfig.getLsSlaName()) {
      for (Map.Entry<String, String> entry : slaEntry.entrySet()) {
        String slaKey = entry.getKey();
        String actualSlaName = entry.getValue();

        Boolean breached = slaBreaches.getOrDefault(actualSlaName, null);
        String status;

        if (Boolean.TRUE.equals(breached)) {
          status = "Quá hạn";
        } else if (Boolean.FALSE.equals(breached)) {
          status = "Đúng hạn";
        } else {
          status = "Không có thông tin";
        }

        slaVariables.put(slaKey, status);
        log.info("SLA Key: {}, Actual SLA Name: {}, Status: {}", slaKey, actualSlaName, status);
      }
    }

    String status = "error";
    JsonNode issueData = jiraService.getIssueDetails(jiraTaskKey);
    if (issueData != null) {
      status = issueData.get("fields").get("status").get("name").asText();
    }
    slaVariables.put("end_issue_status", status);

    log.info("Final SLA Variables to be returned: {}", slaVariables);
    processInstanceService.setVariablesToProcessInstance(
        String.valueOf(job.getProcessInstanceKey()), slaVariables);
    // Update JSON payload in database
    Optional<IssueProcessInstance> optionalInstance =
        issueProcessInstanceService.getByIssueKey(jiraTaskKey);
    if (optionalInstance.isEmpty()) {
      log.warn("No process instance found with issueKey: {}", jiraTaskKey);
      return;
    }

    IssueProcessInstance instance = optionalInstance.get();

    try {
      ObjectMapper mapper = new ObjectMapper();
      ObjectNode payloadNode = (ObjectNode) mapper.readTree(instance.getPayload());

      for (Map.Entry<String, Object> entry : slaVariables.entrySet()) {
        payloadNode.put(entry.getKey(), entry.getValue().toString());
      }

      instance.setPayload(payloadNode.toString());
      issueProcessInstanceService.save(instance);

      log.info("Updated payload for issueKey {}", jiraTaskKey);

    } catch (JsonProcessingException e) {
      log.error(
          "Failed to parse or update JSON payload for issueKey {}: {}",
          jiraTaskKey,
          e.getMessage());
    }
  }

  @JobWorker(type = "updateDataInDB")
  public void updateDataInDB(final JobClient client, final ActivatedJob job) {
    log.info("Handling updateDataInDB for process instance {}", job.getProcessInstanceKey());
    Map<String, Object> variables = job.getVariablesAsMap();
    String jiraTaskKey = String.valueOf(variables.get(CommonVariables.ISSUE_KEY));

    try {
      String end_issue_status = String.valueOf(variables.get("end_issue_status"));
      issueProcessInstanceService.updateIssueStatus(jiraTaskKey, end_issue_status);

    } catch (Exception e) {
      log.error("Exception occurred in updateDataInDB: ", e);
    }
  }
}
