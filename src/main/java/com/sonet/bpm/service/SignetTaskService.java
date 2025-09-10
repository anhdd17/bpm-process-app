package com.sonet.bpm.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.config.SignetApiConfig;
import com.sonet.bpm.config.SignetTaskConfig;
import com.sonet.bpm.model.SignetTask;
import com.sonet.bpm.repository.SignetTaskRepository;
import com.sonet.bpm.util.JsonUtil;
import java.time.LocalDateTime;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
public class SignetTaskService {
  @Autowired private RestTemplate restTemplate;

  private final SignetTaskConfig signetTaskConfig;
  private final SignetTaskRepository signetTaskRepository;

  @Autowired
  public SignetTaskService(SignetTaskConfig config, SignetTaskRepository signetTaskRepository) {
    this.signetTaskConfig = config;
    this.signetTaskRepository = signetTaskRepository;
  }

  public SignetTask getSignetTaskByTaskId(String signetTaskId) {
    log.info("Retrieving SignetTask with ID: {}", signetTaskId);
    return signetTaskRepository
        .findBySignetTaskId(signetTaskId)
        .orElseThrow(
            () -> {
              log.warn("SignetTask not found for ID: {}", signetTaskId);
              return new RuntimeException("SignetTask not found with ID: " + signetTaskId);
            });
  }

  public SignetTask saveSignetTask(
      String signetTaskId, String variables, String processInstanceKey, String taskDefinitionId) {
    log.info(
        "Saving new SignetTask with signetTaskId: {}, processInstanceKey: {}, taskDefinitionId: {}",
        signetTaskId,
        processInstanceKey,
        taskDefinitionId);

    SignetTask task =
        SignetTask.builder()
            .signetTaskId(signetTaskId)
            .variables(variables)
            .processInstanceKey(processInstanceKey)
            .taskDefinitionId(taskDefinitionId)
            .createdAt(LocalDateTime.now())
            .build();

    SignetTask saved = signetTaskRepository.save(task);
    log.info("SignetTask saved successfully with DB ID: {}", saved.getId());

    return saved;
  }

  public Map<String, Object> createTaskOnSignet(
      SignetApiConfig config,
      String title,
      String description,
      String color,
      String priority_id,
      String assignee_id) {
    try {
      // 1. body request
      Map<String, Object> body = new HashMap<>();
      body.put("title", title);
      body.put("description", description);
      body.put("color", color);
      body.put("priority_id", priority_id);
      body.put("assignee_id", assignee_id);

      // 2. Header
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("Host", "projects.signetsystem.com");
      //      headers.setHost(new InetSocketAddress("projects.signetsystem.com", 443));
      // dùng config theo project
      headers.setBearerAuth(config.getBearerToken());
      ObjectMapper mapper = new ObjectMapper();
      String jsonBody = mapper.writeValueAsString(body);
      String fullUrl = config.getUrl() + "create";
      log.info("====== [Signet API Request] ======");
      log.info("➡️ URL: {}", fullUrl);
      log.info("➡️ Method: {}", HttpMethod.POST);
      log.info("➡️ Headers: {}", headers.toSingleValueMap().toString());
      log.info("➡️ Body: {}", jsonBody);
      ;

      // 3. Request
      HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(body, headers);
      // dùng config theo project
      ResponseEntity<String> response =
          restTemplate.exchange(fullUrl, HttpMethod.POST, requestEntity, String.class);

      log.info("====== [Signet API Response] ======");
      log.info("✅ Status Code: {}", response.getStatusCode());
      log.info("✅ Body: {}", response.getBody());
      return mapper.readValue(response.getBody(), new TypeReference<>() {});

    } catch (Exception e) {
      log.error("❌ Error while calling createTaskOnSignet", e);
      throw new RuntimeException("Create task failed", e);
    }
  }

  public Map<String, String> extractStatusChangeWithTaskId(Map<String, Object> payload) {
    Map<String, String> result = new HashMap<>();

    var changelog = JsonUtil.getMap(payload, "changelog");
    var items = JsonUtil.getList(changelog, "items");

    for (Object itemObj : items) {
      var item = JsonUtil.asMap(itemObj);
      if (!"status".equals(item.get("field"))) continue;

      var oldData = JsonUtil.getMap(item, "old_data");
      var newData = JsonUtil.getMap(item, "new_data");

      String oldId = JsonUtil.asString(oldData.get("id"));
      String newId = JsonUtil.asString(newData.get("id"));
      String taskId = JsonUtil.asString(JsonUtil.getMap(payload, "task").get("id"));

      if (oldId != null && newId != null && taskId != null) {
        result.put("task_id", taskId);
        result.put("old_status_id", oldId);
        result.put("new_status_id", newId);
        return result;
      }
    }

    return Collections.emptyMap();
  }
}
