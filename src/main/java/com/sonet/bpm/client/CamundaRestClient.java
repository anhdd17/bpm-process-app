package com.sonet.bpm.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sonet.bpm.config.ChangeConfig;
import com.sonet.bpm.config.TaskListConfig;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ParseException;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class CamundaRestClient {
  private final String operate_base_url;
  private final String authorUrl;
  private final String clientId;
  private final String clientSecretId;
  private TaskListConfig taskListConfig;
  private UserTaskClient userTaskClient;
  private static final ObjectMapper objectMapper = new ObjectMapper();
  @Autowired private ChangeConfig changeConfig;

  public CamundaRestClient(
      UserTaskClient userTaskClient,
      TaskListConfig taskListConfig,
      @Value("${operate.baseUrl}") String operate_base_url) {
    this.userTaskClient = userTaskClient;
    this.authorUrl = taskListConfig.getAuthUrl();
    this.clientId = taskListConfig.getClientId();
    this.clientSecretId = taskListConfig.getClientSecret();
    this.operate_base_url = operate_base_url;
  }

  private JsonNode sendPostRequest(String url, String jsonBody) throws IOException {
    try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
      HttpPost request = new HttpPost(url);
      String accessToken = userTaskClient.getAccessToken(authorUrl, clientId, clientSecretId);
      request.setHeader("Authorization", "Bearer " + accessToken);
      request.setHeader("Content-Type", "application/json");
      request.setEntity(new StringEntity(jsonBody));
      try (CloseableHttpResponse response = httpClient.execute(request)) {
        String responseBody = EntityUtils.toString(response.getEntity());
        if (responseBody == null || responseBody.trim().isEmpty()) {
          return objectMapper.createObjectNode();
        }
        return objectMapper.readTree(responseBody);
      }
    } catch (ParseException e) {
      throw new RuntimeException(e);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  public JsonNode getActiveProcessInstances() throws IOException {
    String url = operate_base_url + "/v1/process-instances/search";
    ObjectMapper objectMapper = new ObjectMapper();
    ObjectNode filterNode = objectMapper.createObjectNode();
    filterNode.put("state", "ACTIVE");
    filterNode.put("bpmnProcessId", changeConfig.getProcessDefinitionId());

    ObjectNode requestNode = objectMapper.createObjectNode();
    requestNode.set("filter", filterNode);
    requestNode.put("size", 100);

    String requestBody = objectMapper.writeValueAsString(requestNode);
    return sendPostRequest(url, requestBody);
  }

  public JsonNode getActiveProcessInstances(String processDefinitionId) throws IOException {
    String url = operate_base_url + "/v1/process-instances/search";
    ObjectMapper objectMapper = new ObjectMapper();
    ObjectNode filterNode = objectMapper.createObjectNode();
    filterNode.put("state", "ACTIVE");
    filterNode.put("bpmnProcessId", processDefinitionId);

    ObjectNode requestNode = objectMapper.createObjectNode();
    requestNode.set("filter", filterNode);
    requestNode.put("size", 100);

    String requestBody = objectMapper.writeValueAsString(requestNode);
    return sendPostRequest(url, requestBody);
  }

  public String getIssueKey(Long processInstanceKey) throws IOException {
    String url = operate_base_url + "/v1/variables/search";
    String requestBody =
        String.format(
            "{\"filter\": {\"processInstanceKey\": %d, \"name\": \"issueKey\"}}",
            processInstanceKey);
    JsonNode response = sendPostRequest(url, requestBody);
    if (response.has("items") && response.get("items").size() > 0) {
      return response.get("items").get(0).get("value").asText();
    }
    return null;
  }

  public boolean checkIssueKeyExists(String issueKey) throws IOException {
    log.info("Checking if issueKey exists: " + issueKey);
    JsonNode instances = getActiveProcessInstances();
    log.info("Received process instances: " + instances);
    if (instances.has("items")) {
      for (JsonNode instance : instances.get("items")) {
        Long processInstanceKey = instance.get("key").asLong();
        String existingIssueKey = getIssueKey(processInstanceKey);
        if (existingIssueKey != null) {
          existingIssueKey = existingIssueKey.replaceAll("^\"|\"$", "");
          log.info("Found existing issueKey: " + existingIssueKey);
          if (issueKey.equals(existingIssueKey)) {
            return true;
          }
        } else {
          log.warn("Issue key is null for processInstanceKey: " + processInstanceKey);
        }
      }
    }
    return false;
  }

  public boolean checkIssueKeyExists(String issueKey, String processDefinitionId)
      throws IOException {
    log.info("Checking if issueKey exists: " + issueKey);
    JsonNode instances = getActiveProcessInstances(processDefinitionId);
    log.info("Received process instances: " + instances);
    if (instances.has("items")) {
      for (JsonNode instance : instances.get("items")) {
        Long processInstanceKey = instance.get("key").asLong();
        String existingIssueKey = getIssueKey(processInstanceKey);
        if (existingIssueKey != null) {
          existingIssueKey = existingIssueKey.replaceAll("^\"|\"$", "");
          log.info("Found existing issueKey: " + existingIssueKey);
          if (issueKey.equals(existingIssueKey)) {
            return true;
          }
        } else {
          log.warn("Issue key is null for processInstanceKey: " + processInstanceKey);
        }
      }
    }
    return false;
  }

  public JsonNode cancelProcessInstance(long processInstanceKey) throws IOException {
    String url = operate_base_url + "/v1/process-instances/" + processInstanceKey + "/cancel";
    log.info("Cancelling process instance: {}", processInstanceKey);
    return sendPostRequest(url, "{}");
  }
}
