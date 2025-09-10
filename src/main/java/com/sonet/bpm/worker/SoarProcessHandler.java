package com.sonet.bpm.worker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.client.SoarClient;
import com.sonet.bpm.model.SoarProcess;
import com.sonet.bpm.service.SoarService;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import java.time.LocalDateTime;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SoarProcessHandler {
  @Autowired SoarClient soarClient;
  @Autowired private SoarService soarService;

  @Value("${soar.hard-token}")
  private String hardToken;

  //  @JobWorker(type = "reAssignee")
  //  public void reassignToTier1(final JobClient client, final ActivatedJob job) {
  //    log.info("Handling reAssignee for process instance {}", job.getProcessInstanceKey());
  //    final Map<String, Object> variables = job.getVariablesAsMap();
  //    log.trace("process variables {}", variables);
  //    String case_id = String.valueOf(variables.getOrDefault("case_id", "default-id"));
  //    String assignee = String.valueOf(variables.getOrDefault("assignee", "systembpm"));
  //    String assignGroup = String.valueOf(variables.getOrDefault("assignGroup", "tier01"));
  //    String reason = String.valueOf(variables.getOrDefault("reason", "reassign"));
  //    String tenancyCode = String.valueOf(variables.getOrDefault("tenancyCode", "A05"));
  //    soarClient.swapIncidentUser(case_id, hardToken, assignee, assignGroup, reason, tenancyCode);
  //  }

  // Jobworker for reassign user by using api swap userin process soar bpmn
  @JobWorker(type = "reAssignee")
  public void reassignToTier1(final JobClient client, final ActivatedJob job) {
    log.info("Handling reAssignee for process instance {}", job.getProcessInstanceKey());
    final Map<String, Object> variables = job.getVariablesAsMap();
    log.trace("process variables {}", variables);
    String case_id = String.valueOf(variables.getOrDefault("case_id", "default-id"));
    String assignee = String.valueOf(variables.get("username"));
    String assignGroup = String.valueOf(variables.getOrDefault("assignGroup", "tier01"));
    String reason = String.valueOf(variables.getOrDefault("reason", "reassign"));
    String tenancyCode = String.valueOf(variables.getOrDefault("tenancyCode", "A05"));
    String departmentCode = "";
    try {
      Map<String, Object> valuesMap = (Map<String, Object>) variables.get("values");
      departmentCode = String.valueOf(valuesMap.getOrDefault("department_code", ""));
    } catch (Exception e) {
      log.error("Error parsing 'values' JSON", e);
    }
    if (!departmentCode.equalsIgnoreCase(assignGroup)) {
      soarClient.swapIncidentUser(case_id, hardToken, assignee, assignGroup, reason, tenancyCode);
    } else {
      log.info(
          "No need to reassign since this ticket has already reassigned for {} department",
          assignGroup);
    }
  }

  @JobWorker(type = "updateCaseDetail")
  public void updateCaseDetail(final JobClient client, final ActivatedJob job) {
    log.info("Handling updateCaseDetail for process instance {}", job.getProcessInstanceKey());
    final Map<String, Object> variables = job.getVariablesAsMap();
    log.trace("process variables updateCaseDetail {}", variables);
    String case_id = String.valueOf(variables.getOrDefault("case_id", "default-id"));
    String catalog_type_code =
        String.valueOf(variables.getOrDefault("catalog_type_code", "catalog_type_code"));
    String assignee = String.valueOf(variables.getOrDefault("username", "systembpm"));
    String tenancyCode = String.valueOf(variables.getOrDefault("tenancy_code", "A05"));
    soarClient.updateCase(case_id, hardToken, catalog_type_code, assignee, tenancyCode);
  }

  @JobWorker(type = "storeProcess")
  public void storeProcessInstance(final JobClient client, final ActivatedJob job) {
    try {
      //      log.info("Storing process instance {} into MongoDB", job.getProcessInstanceKey());
      log.info("Storing process instance {} into Postgres", job.getProcessInstanceKey());

      Map<String, Object> variables = job.getVariablesAsMap();
      String caseId = String.valueOf(variables.getOrDefault("case_id", "default-id"));

      ObjectMapper objectMapper = new ObjectMapper();
      String variablesConvert = objectMapper.writeValueAsString(variables);
      SoarProcess process =
          SoarProcess.builder()
              .caseId(caseId)
              .variables(variablesConvert)
              .processInstanceKey(String.valueOf(job.getProcessInstanceKey()))
              .processDefinitionId(job.getBpmnProcessId())
              .createdAt(LocalDateTime.now())
              .build();

      soarService.saveSoarProcess(process);
      log.info(
          "Successfully stored process instance {} into Postgres", job.getProcessInstanceKey());
    } catch (Exception e) {
      log.error(
          "Failed to store process instance {} into Postgres due to: {}",
          job.getProcessInstanceKey(),
          e.getMessage(),
          e);
    }
  }
}
