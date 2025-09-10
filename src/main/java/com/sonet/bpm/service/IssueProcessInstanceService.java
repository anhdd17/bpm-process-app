package com.sonet.bpm.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.model.IssueProcessInstance;
import com.sonet.bpm.repository.IssueProcessInstanceRepository;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class IssueProcessInstanceService {
  private final ObjectMapper objectMapper = new ObjectMapper();
  @Autowired private IssueProcessInstanceRepository repository;

  // method to save all new infor
  public IssueProcessInstance save(IssueProcessInstance instance) {
    return repository.save(instance);
  }

  public void saveIssueInfo(
      String issueKey,
      String projectKey,
      String issueStatus,
      Long processInstanceId,
      Map<String, Object> variables) {
    try {
      String payloadJson = objectMapper.writeValueAsString(variables);
      IssueProcessInstance entity = new IssueProcessInstance();
      entity.setIssueKey(issueKey);
      entity.setIssueStatus(issueStatus);
      entity.setProjectKey(projectKey);
      entity.setProcessInstanceId(processInstanceId);
      entity.setPayload(payloadJson);

      log.info(
          "About to save: issueKey={}, issueStatus={}, projectKey={}, processInstanceId={}, payload={}",
          entity.getIssueKey(),
          entity.getIssueStatus(),
          entity.getProjectKey(),
          entity.getProcessInstanceId(),
          entity.getPayload());

      // Save the entity to the repository
      repository.save(entity);

      // Log successful save operation
      log.info(
          "Successfully saved issue to POSTGRES info for issueKey: {} with processInstanceId: {}",
          issueKey,
          processInstanceId);
    } catch (Exception e) {
      // Log failure to save
      log.error(
          "Failed to save issue info to POSTGRES for issueKey: {} with processInstanceId: {}",
          issueKey,
          processInstanceId,
          e);
    }
  }

  public Optional<IssueProcessInstance> getByIssueKey(String issueKey) {
    try {
      Optional<IssueProcessInstance> entity = repository.findByIssueKey(issueKey);
      if (entity.isPresent()) {
        log.info("Successfully retrieved issue info for issueKey: {}", issueKey);
      } else {
        log.warn("No issue found for issueKey: {}", issueKey);
      }
      return entity;
    } catch (Exception e) {
      log.error("Error retrieving issue info for issueKey: {}", issueKey, e);
      return Optional.empty();
    }
  }

  //  public boolean updateIssueStatus(String issueKey, String newStatus) {
  //    try {
  //      Optional<IssueProcessInstance> optional = repository.findByIssueKey(issueKey);
  //      if (optional.isPresent()) {
  //        IssueProcessInstance entity = optional.get();
  //        entity.setIssueStatus(newStatus);
  //        repository.save(entity);
  //        return true;
  //      }
  //      return false;
  //    } catch (Exception e) {
  //      log.error("Failed to update issueStatus for issueKey: {}", issueKey, e);
  //      return false;
  //    }
  //  }

  public boolean updateIssueStatus(String issueKey, String newStatus) {
    log.info("Start updateing status in DB if needed");
    try {
      int updatedRows = repository.updateIssueStatusByIssueKey(issueKey, newStatus);
      if (updatedRows > 0) {
        log.info("Updated {} rows", updatedRows);
        return true;
      } else {
        log.warn("No record found to update for issueKey: {}", issueKey);
        return false;
      }
    } catch (Exception e) {
      log.error("Failed to update issueStatus for issueKey: {}", issueKey, e);
      return false;
    }
  }

  public boolean deleteByIssueKey(String issueKey) {
    log.info("Start deleting all records for issueKey: {}", issueKey);
    try {
      int deletedRows = repository.deleteAllByIssueKey(issueKey);
      if (deletedRows > 0) {
        log.info("Deleted {} rows for issueKey={}", deletedRows, issueKey);
        return true;
      } else {
        log.warn("No records found to delete for issueKey={}", issueKey);
        return false;
      }
    } catch (Exception e) {
      log.error("Failed to delete records for issueKey: {}", issueKey, e);
      return false;
    }
  }
}
