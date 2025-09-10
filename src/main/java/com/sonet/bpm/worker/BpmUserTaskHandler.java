package com.sonet.bpm.worker;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sonet.bpm.common.enums.UserTaskStatus;
import com.sonet.bpm.model.BpmUserTask;
import com.sonet.bpm.service.BpmUserTaskService;
import com.sonet.bpm.util.JsonUtil;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class BpmUserTaskHandler {
  @Autowired JsonUtil jsonUtil;
  @Autowired BpmUserTaskService bpmUserTaskService;

  @JobWorker(type = "savingBpmUserTaskToDb")
  public void savingBpmUserTaskToDb(final JobClient client, final ActivatedJob job)
      throws JsonProcessingException {
    final Map<String, Object> variables = job.getVariablesAsMap();
    String processInstanceKey = String.valueOf(job.getProcessInstanceKey());
    log.info("process variables {} with processInstanceKey {}", variables, processInstanceKey);
    Map<String, Object> bpmUserTaskHashMap = (Map<String, Object>) variables.get("bpmUserTask");
    BpmUserTask bpmUserTask = jsonUtil.parse(bpmUserTaskHashMap, BpmUserTask.class);
    bpmUserTask.setProcessInstanceKey(processInstanceKey);
    bpmUserTask.setStatus(UserTaskStatus.CREATED);
    Long userTaskIdInDb = bpmUserTaskService.savingBpmUserTask(bpmUserTask);
    log.info(
        "Handling savingBpmUserTaskToDb for process instance key with bpmUserTask {}", bpmUserTask);
    Map<String, Object> variablesReturn = new HashMap<>();
    variablesReturn.put("userTaskIdInDb", String.valueOf(userTaskIdInDb));
    client.newCompleteCommand(job.getKey()).variables(variablesReturn).send().join();
  }

  @JobWorker(type = "completeBpmUserTask")
  public void completeUserTask(final JobClient client, final ActivatedJob job) {
    log.info(
        "Handling job 'completeUserTask' for process instance key: {}",
        job.getProcessInstanceKey());
    final Map<String, Object> variables = job.getVariablesAsMap();
    final Object taskIdObj = variables.get("userTaskIdInDb");
    // Kiểm tra và xử lý lỗi nếu không có ID
    if (taskIdObj == null) {
      log.error("Job failed: Variable 'userTaskIdInDb' is missing. Cannot complete task.");
      client
          .newFailCommand(job.getKey())
          .retries(0)
          .errorMessage("Variable 'userTaskIdInDb' is required but was not found.")
          .send()
          .join();
      return;
    }
    try {
      Long userTaskId = Long.parseLong(taskIdObj.toString());
      log.info("Calling completeTask service for task ID: {}", userTaskId);
      bpmUserTaskService.completeUserTask(userTaskId);
      log.info("Task with ID {} completed successfully in DB.", userTaskId);
      client.newCompleteCommand(job.getKey()).send().join();
    } catch (NumberFormatException e) {
      log.error(
          "Job failed: Variable 'userTaskIdInDb' is not a valid number. Value: {}", taskIdObj);
      client
          .newFailCommand(job.getKey())
          .retries(0)
          .errorMessage("Variable 'userTaskIdInDb' must be a valid number.")
          .send()
          .join();
    } catch (Exception e) {
      log.error("An unexpected error occurred while completing task: {}", e.getMessage());
      client
          .newFailCommand(job.getKey())
          .retries(job.getRetries() - 1)
          .errorMessage("Error calling BpmUserTaskService: " + e.getMessage())
          .send()
          .join();
    }
  }
}
