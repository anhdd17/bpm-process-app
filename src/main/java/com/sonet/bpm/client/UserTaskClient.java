package com.sonet.bpm.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.config.CommonVariables;
import com.sonet.bpm.config.TaskListConfig;
import com.sonet.bpm.exception.CustomizeException;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.springframework.http.*;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@Component
@Slf4j
public class UserTaskClient {
  private TaskListConfig taskListConfig;
  private final String authorUrl;
  private final String clientId;
  private final String clientSecretId;
  private final String taskListBaseUrl;

  public UserTaskClient(TaskListConfig taskListConfig) {
    this.taskListConfig = taskListConfig;
    this.authorUrl = taskListConfig.getAuthUrl();
    this.clientId = taskListConfig.getClientId();
    this.clientSecretId = taskListConfig.getClientSecret();
    this.taskListBaseUrl = taskListConfig.getBaseUrl();
  }

  public String searchTaskByVariables(String processInstanceId, String jiraTaskKey)
      throws Exception {
    // get access token for next apis
    String accessToken = getAccessToken(authorUrl, clientId, clientSecretId);
    if (StringUtils.isNotEmpty(accessToken)) {
      // search user tasks are activated
      List<Map<String, Object>> userTasks =
          searchUserTask(accessToken, taskListBaseUrl + "/v1/tasks/search", processInstanceId);
      if (CollectionUtils.isNotEmpty(userTasks)) {
        for (Map<String, Object> userTask : userTasks) {
          // get variables for filters Id and Value matching with input.
          List<Map<String, Object>> lsTaskVariables =
              getTaskVariables(accessToken, taskListBaseUrl, String.valueOf(userTask.get("id")));
          for (Map<String, Object> taskVariables : lsTaskVariables) {
            if (taskVariables.get("name").toString().equalsIgnoreCase(CommonVariables.JIRA_TASK_KEY)
                && taskVariables
                    .get("value")
                    .toString()
                    .equalsIgnoreCase(String.format("\"%s\"", jiraTaskKey))) {
              return String.valueOf(userTask.get("id"));
            }
          }
        }
      }
    }
    return null;
  }

  public String searchUniqueUserTask(
      String processInstanceKey, String processDefinitionKey, HashMap<String, String> variables)
      throws Exception {
    log.info("Start prepare for call api to searchUniqueUserTask");

    // Lấy access token
    String accessToken = getAccessToken(authorUrl, clientId, clientSecretId);
    if (StringUtils.isEmpty(accessToken)) {
      log.warn("Access token is null or empty, cannot call API");
      return null;
    }
    log.info("Access token retrieved successfully");

    // Build payload
    Map<String, Object> payload = new HashMap<>();
    payload.put("state", "CREATED");
    if (StringUtils.isNotBlank(processDefinitionKey)) {
      payload.put("processDefinitionKey", processDefinitionKey);
      log.info("processDefinitionKey = {}", processDefinitionKey);
    }
    payload.put("processInstanceKey", processInstanceKey);
    log.info("processInstanceKey = {}", processInstanceKey);

    // taskVariables
    List<Map<String, Object>> taskVars = new ArrayList<>();
    for (Map.Entry<String, String> entry : variables.entrySet()) {
      Map<String, Object> var = new HashMap<>();
      var.put("name", entry.getKey());
      var.put("value", String.format("\"%s\"", entry.getValue()));
      var.put("operator", "eq");
      taskVars.add(var);
      log.debug("Added taskVariable: name={}, value={}", entry.getKey(), entry.getValue());
    }
    payload.put("taskVariables", taskVars);

    // Log payload JSON
    ObjectMapper objectMapper = new ObjectMapper();
    log.info("Final payload = {}", objectMapper.writeValueAsString(payload));

    // Gọi API POST
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
    headers.setBearerAuth(accessToken);
    HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
    RestTemplate restTemplate = new RestTemplate();
    String url = taskListBaseUrl + "/v1/tasks/search";
    log.info("Calling API: {}", url);

    ResponseEntity<List> response =
        restTemplate.exchange(url, HttpMethod.POST, request, List.class);

    log.info("API response status = {}", response.getStatusCode());
    if (response.getBody() != null) {
      log.info("API response body = {}", objectMapper.writeValueAsString(response.getBody()));
    }

    if (response.getStatusCode().is2xxSuccessful()
        && response.getBody() != null
        && !response.getBody().isEmpty()) {
      Map<String, Object> firstTask = (Map<String, Object>) response.getBody().get(0);
      String taskId = String.valueOf(firstTask.get("id"));
      log.info("First taskId found = {}", taskId);
      return taskId;
    }

    log.warn(
        "No tasks found for given processInstanceKey={}, processDefinitionKey={}",
        processInstanceKey,
        processDefinitionKey);
    return null;
  }

  public List<String> searchListUserTasks(
      String processInstanceKey, String processDefinitionKey, Map<String, String> variables)
      throws Exception {
    log.info("Start search user task");
    // Lấy access token
    String accessToken = getAccessToken(authorUrl, clientId, clientSecretId);
    if (StringUtils.isEmpty(accessToken)) {
      return Collections.emptyList();
    }

    // Build payload
    Map<String, Object> payload = new HashMap<>();
    payload.put("state", "CREATED");
    payload.put("processDefinitionKey", processDefinitionKey);
    payload.put("processInstanceKey", processInstanceKey);

    // taskVariables
    List<Map<String, Object>> taskVars = new ArrayList<>();
    for (Map.Entry<String, String> entry : variables.entrySet()) {
      Map<String, Object> var = new HashMap<>();
      var.put("name", entry.getKey());
      var.put("value", String.format("\"%s\"", entry.getValue())); // giữ nguyên format có ""
      var.put("operator", "eq");
      taskVars.add(var);
    }
    payload.put("taskVariables", taskVars);

    // Gọi API POST
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
    headers.setBearerAuth(accessToken);

    HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
    RestTemplate restTemplate = new RestTemplate();

    String url = taskListBaseUrl + "/v1/tasks/search";
    ResponseEntity<List> response =
        restTemplate.exchange(url, HttpMethod.POST, request, List.class);

    List<String> taskIds = new ArrayList<>();
    if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
      for (Object obj : response.getBody()) {
        Map<String, Object> task = (Map<String, Object>) obj;
        taskIds.add(String.valueOf(task.get("id")));
      }
    }
    return taskIds;
  }

  public String searchUserTaskByProperties(String processInstanceId, String task_definition_id)
      throws Exception {
    // get access token for next apis
    String accessToken = getAccessToken(authorUrl, clientId, clientSecretId);
    if (StringUtils.isNotEmpty(accessToken)) {
      // Search user tasks by task definition ID
      List<Map<String, Object>> userTasks =
          searchUserTaskByTaskDefinition(
              accessToken,
              taskListBaseUrl + "/v1/tasks/search",
              processInstanceId,
              task_definition_id);
      if (CollectionUtils.isNotEmpty(userTasks)) {
        log.info(
            "Found {} user task(s) for taskDefinitionId: {}", userTasks.size(), task_definition_id);
        Map<String, Object> userTask = userTasks.get(0); // get the first and only item
        log.info("Retrieved first user task: {}", userTask);
        return userTasks.get(0).get("id").toString();
      } else {
        log.warn("No user tasks found for taskDefinitionId: {}", task_definition_id);
      }
    } else {
      log.warn("Access token is empty. Skipping task search.");
    }
    return null;
  }

  //  public Map<String, Object> completedTask(String taskId, List<Map<String, Object>> variables)
  //      throws Exception {
  //    String accessToken = getAccessToken(authorUrl, clientId, clientSecretId);
  //    if (StringUtils.isNotEmpty(accessToken)) {
  //      // Cấu hình RestTemplate để hỗ trợ PATCH
  //      CloseableHttpClient httpClient = HttpClients.createDefault();
  //      RestTemplate restTemplate =
  //          new RestTemplate(new HttpComponentsClientHttpRequestFactory(httpClient));
  //      restTemplate.getMessageConverters().add(new MappingJackson2HttpMessageConverter());
  //      HttpHeaders headers = new HttpHeaders();
  //      headers.setContentType(MediaType.APPLICATION_JSON);
  //      headers.setBearerAuth(accessToken);
  //      String url = String.format(taskListBaseUrl + "/v1/tasks/%s/complete", taskId);
  //      Map<String, Object> requestBody = new HashMap<>();
  //      requestBody.put("variables", variables);
  //      // Log payload trước khi gửi request
  //      log.info("Request Payload: {}", new ObjectMapper().writeValueAsString(requestBody));
  //      HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
  //      // Gửi request PATCH đến Camunda API
  //      ResponseEntity<String> response =
  //          restTemplate.exchange(url, HttpMethod.PATCH, entity, String.class);
  //      if (response.getStatusCode().is2xxSuccessful()) {
  //        try {
  //          Map<String, Object> mRs =
  //              new ObjectMapper()
  //                  .readValue(response.getBody(), new TypeReference<Map<String, Object>>() {});
  //          return mRs;
  //        } catch (Exception exp) {
  //          throw exp;
  //        }
  //      }
  //      throw new CustomizeException(response.getBody());
  //    }
  //    throw new CustomizeException("can not get access token.");
  //  }

  public void completedTask(String taskId, List<Map<String, Object>> variables) {
    log.info(" Starting completedTask for taskId: {}", taskId);

    try {
      log.info("Variables: {}", new ObjectMapper().writeValueAsString(variables));

      String accessToken = getAccessToken(authorUrl, clientId, clientSecretId);
      if (StringUtils.isBlank(accessToken)) {
        throw new CustomizeException("Cannot obtain access token from auth server.");
      }

      log.info("Access token obtained");

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.setBearerAuth(accessToken);

      String url = String.format("%s/v1/tasks/%s/complete", taskListBaseUrl, taskId);
      log.info(" Request URL: {}", url);

      Map<String, Object> requestBody = Map.of("variables", variables);
      log.info("Request Payload: {}", new ObjectMapper().writeValueAsString(requestBody));

      HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
      CloseableHttpClient httpClient = HttpClients.createDefault();
      RestTemplate restTemplate =
          new RestTemplate(new HttpComponentsClientHttpRequestFactory(httpClient));
      // Tạo RestTemplate chỉ 1 lần ở constructor/service
      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.PATCH, entity, String.class);

      log.info("Response Status Code: {}", response.getStatusCode());
      log.info("Response Body: {}", response.getBody());

      if (response.getStatusCode().is2xxSuccessful()) {
        new ObjectMapper().readValue(response.getBody(), new TypeReference<>() {});
      } else {
        throw new CustomizeException("Failed to complete task: " + response.getBody());
      }

    } catch (CustomizeException ce) {
      log.error("❗ CustomizeException: {}", ce.getMessage(), ce);
      throw ce;
    } catch (Exception e) {
      log.error("Unexpected exception in completedTask", e);
      throw new CustomizeException("Unexpected error occurred in completedTask", e);
    }
  }

  public void completeTaskV2(String userTaskKey, Map<String, Object> variables, String action) {
    log.info("Starting completeTaskV2 for userTaskKey: {}", userTaskKey);

    try {
      // Lấy access token (logic giữ nguyên)
      String accessToken = getAccessToken(authorUrl, clientId, clientSecretId);
      if (StringUtils.isBlank(accessToken)) {
        throw new CustomizeException("Cannot obtain access token from auth server.");
      }
      log.info("Access token obtained successfully.");

      // Chuẩn bị headers
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.setBearerAuth(accessToken);

      // Xây dựng URL
      String url = String.format("%s/v2/user-tasks/%s/completion", taskListBaseUrl, userTaskKey);
      log.info("Request URL: {}", url);

      // 2. Xây dựng request body một cách linh hoạt
      Map<String, Object> requestBody = new HashMap<>();
      if (variables != null && !variables.isEmpty()) {
        requestBody.put("variables", variables);
      } else {
        requestBody.put("variables", new HashMap<>());
      }

      if (!StringUtils.isBlank(action)) {
        requestBody.put("action", action);
      }

      log.info("Request Payload: {}", new ObjectMapper().writeValueAsString(requestBody));

      // Tạo request entity
      HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
      CloseableHttpClient httpClient = HttpClients.createDefault();
      RestTemplate restTemplate =
          new RestTemplate(new HttpComponentsClientHttpRequestFactory(httpClient));
      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

      log.info("Response Status Code: {}", response.getStatusCode());

      if (response.getStatusCode() != HttpStatus.NO_CONTENT) {
        log.warn(
            "Expected status 204 No Content, but received {}. Response body: {}",
            response.getStatusCode(),
            response.getBody());
        throw new CustomizeException(
            "Failed to complete task. Unexpected response: " + response.getBody());
      }

      log.info("Successfully completed task with key: {}", userTaskKey);

    } catch (JsonProcessingException e) {
      log.error("Error serializing request payload for task {}", userTaskKey, e);
      throw new CustomizeException("Error processing task variables.", e);
    } catch (CustomizeException ce) {
      log.error(
          "❗ A known error occurred while completing task {}: {}", userTaskKey, ce.getMessage());
      throw ce;
    } catch (Exception e) {
      log.error("An unexpected error occurred while completing task {}", userTaskKey, e);
      throw new CustomizeException("Unexpected error occurred while completing task.", e);
    }
  }

  private List<Map<String, Object>> getTaskVariables(String accessToken, String url, String taskId)
      throws Exception {
    RestTemplate restTemplate = new RestTemplate();
    restTemplate.getMessageConverters().add(new MappingJackson2HttpMessageConverter());
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setBearerAuth(accessToken);
    // formatted url append taskid
    url = url + "/v1/tasks/%s/variables/search";
    url = String.format(url, taskId);
    // Tạo body (JSON)
    Map<String, Object> requestBody = new HashMap<>();
    HttpEntity<Map<String, Object>> entity = new HttpEntity<Map<String, Object>>(headers);
    // call to rest api server.
    ResponseEntity<List> response = restTemplate.exchange(url, HttpMethod.POST, entity, List.class);
    try {
      List<Map<String, Object>> lsTaskVariables = response.getBody();
      return lsTaskVariables;
    } catch (Exception exp) {
      throw exp;
    }
  }

  private List<Map<String, Object>> searchUserTask(
      String accessToken, String url, String processInstanceKey) throws Exception {
    RestTemplate restTemplate = new RestTemplate();
    restTemplate.getMessageConverters().add(new MappingJackson2HttpMessageConverter());
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setBearerAuth(accessToken);
    // Tạo body (JSON)
    Map<String, Object> requestBody = new HashMap<>();
    requestBody.put("state", "CREATED");
    requestBody.put("processInstanceKey", processInstanceKey);
    requestBody.put("pageSize", 1000);
    HttpEntity<Map<String, Object>> entity =
        new HttpEntity<Map<String, Object>>(requestBody, headers);
    // call to rest api server.
    ResponseEntity<List> response = restTemplate.exchange(url, HttpMethod.POST, entity, List.class);
    try {
      List<Map<String, Object>> lsUsertask = response.getBody();
      return lsUsertask;
    } catch (Exception exp) {
      throw exp;
    }
  }

  private List<Map<String, Object>> searchUserTaskByTaskDefinition(
      String accessToken, String url, String processInstanceKey, String taskDefinitionId)
      throws Exception {
    RestTemplate restTemplate = new RestTemplate();
    restTemplate.getMessageConverters().add(new MappingJackson2HttpMessageConverter());
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setBearerAuth(accessToken);
    // Tạo body (JSON)
    Map<String, Object> requestBody = new HashMap<>();
    requestBody.put("state", "CREATED");
    requestBody.put("processInstanceKey", processInstanceKey);
    requestBody.put("taskDefinitionId", taskDefinitionId);
    requestBody.put("pageSize", 1000);
    HttpEntity<Map<String, Object>> entity =
        new HttpEntity<Map<String, Object>>(requestBody, headers);
    // call to rest api server.
    ResponseEntity<List> response = restTemplate.exchange(url, HttpMethod.POST, entity, List.class);
    try {
      List<Map<String, Object>> lsUsertask = response.getBody();
      return lsUsertask;
    } catch (Exception exp) {
      throw exp;
    }
  }

  public String getAccessToken(String url, String client_id, String client_secret)
      throws Exception {
    RestTemplate restTemplate = new RestTemplate();
    restTemplate.getMessageConverters().add(new MappingJackson2HttpMessageConverter());
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
    // Tạo body (JSON)
    // 2️⃣ Tạo body dữ liệu
    MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
    formData.add("grant_type", "client_credentials");
    formData.add("client_id", client_id);
    formData.add("client_secret", client_secret);

    HttpEntity<MultiValueMap<String, String>> entity =
        new HttpEntity<MultiValueMap<String, String>>(formData, headers);
    // call to rest api server.
    ResponseEntity<String> response =
        restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
    try {
      Map<String, Object> mRs =
          new ObjectMapper()
              .readValue(response.getBody(), new TypeReference<Map<String, Object>>() {});
      return mRs.get("access_token").toString();
    } catch (Exception exp) {
      throw exp;
    }
  }
}
