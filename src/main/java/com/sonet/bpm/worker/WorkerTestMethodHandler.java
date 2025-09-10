package com.sonet.bpm.worker;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sonet.bpm.client.RestClient;
import com.sonet.bpm.dto.BlockchainInfo;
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
public class WorkerTestMethodHandler {

  @Autowired private RestClient restClient;
  @Autowired private JsonUtil jsonUtil;

  @JobWorker(type = "workerTestMethodRetry")
  public void buildMessageContent(final JobClient client, final ActivatedJob job) {
    log.info("Handling workerTestMethodRetry for process instance");
    Map<String, Object> variablesReturn = new HashMap<>();
    variablesReturn.put("JiraTaskId", "ahihi");
    client.newCompleteCommand(job.getKey()).variables(variablesReturn).send().join();
  }

  @JobWorker(type = "workerTestMethodRetryWithVariable")
  public void workerTestMethodRetryWithVariable(final JobClient client, final ActivatedJob job) {
    final Map<String, Object> variables = job.getVariablesAsMap();
    log.trace("process variables {}", variables);
    String JiraTaskId = String.valueOf(variables.getOrDefault("JiraTaskId", "default-id"));
    log.info("Handling workerTestMethodRetry for process instance  JiraTaskId {}", JiraTaskId);
  }

  @JobWorker(type = "jsonProcessing")
  public void jsonProcessing(final JobClient client, final ActivatedJob job)
      throws JsonProcessingException {
    final Map<String, Object> variables = job.getVariablesAsMap();
    Map<String, Object> blockchainInfoMap = (Map<String, Object>) variables.get("blockchainInfo");
    // convert Map → POJO
    BlockchainInfo reqExtra = jsonUtil.parse(blockchainInfoMap, BlockchainInfo.class);
    log.info("process jsonProcessing variables reqExtra {}", reqExtra);
    //    BlockchainInfo reqExtra = jsonUtil.parse(blockchainInfo, BlockchainInfo.class);
    log.info("process jsonProcessing variables  blockchainInfoMap {}", blockchainInfoMap);
  }
}
