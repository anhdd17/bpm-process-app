package com.sonet.bpm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.config.ChangeConfig;
import com.sonet.bpm.config.CommonVariables;
import com.sonet.bpm.config.DayoffConfig;
import com.sonet.bpm.config.JiraConfig;
import com.sonet.bpm.dto.JiraIssues;
import com.sonet.bpm.exception.JiraApiException;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
public class JiraService {
  @Autowired private DayoffConfig dayoffConfig;
  private final JiraConfig jiraConfig;
  private final ChangeConfig changeConfig;
  private final ObjectMapper objectMapper;

  private final String jiraApiUrl;
  private final String jiraBearerToken;
  private final String workingType;
  private final String processInstanceID;

  public JiraService(
      JiraConfig jiraConfig,
      ChangeConfig changeConfig,
      ObjectMapper objectMapper,
      @Value("${jira.fields.workingType}") String workingType,
      @Value("${jira.fields.processInstanceID}") String processInstanceID) {
    this.jiraConfig = jiraConfig;
    this.changeConfig = changeConfig;
    this.jiraApiUrl = jiraConfig.getBaseUrl() + "/rest/api/2/issue";
    this.jiraBearerToken = jiraConfig.getApiToken();
    this.workingType = workingType;
    this.processInstanceID = processInstanceID;
    this.objectMapper = objectMapper;
  }

  private final RestTemplate restTemplate = new RestTemplate();
  private final String JIRA_SUMMARY = "summary";
  private final String JIRA_DESCRIPTION = "description";
  private final String JIRA_PROJECT = "project";
  private final String KEY = "key";
  private final String JIRA_ISSUE_TYPE = "issuetype";
  private final String NAME = "name";
  private final String JIRA_ISSUE_TYPE_VALUE = "Sub-task";
  private final String PARENT = "parent";
  // private final String JIRA_PROCESS_INSTANCE_FIELD = "customfield_10400";
  // private final String JIRA_WORKCODE_FIELD = "customfield_10300";
  private final String FIELDS = "fields";

  public String createSubTaskOld(JiraIssues jiraIssues) {
    System.out.println("STARTING CREATE SUB-TASK CALL REST API JIRA");
    try {
      // Kiểm tra xem có parent issue không
      if (jiraIssues.getParentIssueKey() == null || jiraIssues.getParentIssueKey().isEmpty()) {
        throw new IllegalArgumentException("Parent issue key is required for creating a sub-task.");
      }
      Map<String, Object> issue = new HashMap<>();
      Map<String, Object> fields = new HashMap<>();
      fields.put(JIRA_SUMMARY, jiraIssues.getSummary());
      fields.put(JIRA_DESCRIPTION, jiraIssues.getDescription());
      fields.put(JIRA_PROJECT, Map.of(KEY, changeConfig.getProjectId()));
      fields.put(JIRA_ISSUE_TYPE, Map.of(NAME, JIRA_ISSUE_TYPE_VALUE));
      fields.put(PARENT, Map.of(KEY, jiraIssues.getParentIssueKey()));
      fields.put(processInstanceID, jiraIssues.getProcesssInstanceId());
      // Thêm trường assignee (phải là accountId trên Jira Cloud)
      if (jiraIssues.getAssignee() != null && !jiraIssues.getAssignee().isEmpty()) {
        fields.put(CommonVariables.JIRA_ASSIGNEE_NAME, Map.of(NAME, jiraIssues.getAssignee()));
      }
      if (jiraIssues.getWorkCode() != null && !jiraIssues.getWorkCode().isEmpty()) {
        fields.put(workingType, jiraIssues.getWorkCode());
      }
      issue.put(FIELDS, fields);
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("Authorization", "Bearer " + jiraBearerToken);
      HttpEntity<Map<String, Object>> request = new HttpEntity<>(issue, headers);
      ResponseEntity<String> response =
          restTemplate.exchange(jiraApiUrl, HttpMethod.POST, request, String.class);
      if (response.getStatusCode() != HttpStatus.CREATED) {
        log.error("Error: " + response.getStatusCode());
        return null;
      }
      // Lấy phản hồi từ Jira
      String responseBody = response.getBody();
      log.info("Jira Response: " + responseBody);
      // Xử lý phản hồi từ Jira
      ObjectMapper objectMapper = new ObjectMapper();
      JsonNode jsonResponse = objectMapper.readTree(responseBody);
      // Trả về ID của issue nếu có
      return jsonResponse.has(KEY) ? jsonResponse.get(KEY).asText() : null;
    } catch (Exception e) {
      e.printStackTrace();
      return null;
    }
  }

  public String createSubTask(JiraIssues jiraIssues) {
    System.out.println("STARTING CREATE TASK CALL REST API JIRA");
    try {

      Map<String, Object> issue = new HashMap<>();
      Map<String, Object> fields = new HashMap<>();

      // Cấu hình thông tin Task
      fields.put("summary", jiraIssues.getSummary());
      fields.put("description", jiraIssues.getDescription());
      fields.put(JIRA_PROJECT, Map.of(KEY, changeConfig.getProjectId()));
      fields.put("issuetype", Map.of("name", "Task")); // Tạo Task
      fields.put("priority", Map.of("id", "3")); // Medium Priority
      fields.put(processInstanceID, jiraIssues.getProcesssInstanceId());
      // Thêm trường assignee (phải là accountId trên Jira Cloud)
      if (jiraIssues.getAssignee() != null && !jiraIssues.getAssignee().isEmpty()) {
        fields.put(CommonVariables.JIRA_ASSIGNEE_NAME, Map.of(NAME, jiraIssues.getAssignee()));
      }
      if (jiraIssues.getWorkCode() != null && !jiraIssues.getWorkCode().isEmpty()) {
        fields.put(workingType, jiraIssues.getWorkCode());
      }
      // Gán Assignee nếu có
      if (jiraIssues.getAssignee() != null && !jiraIssues.getAssignee().isEmpty()) {
        fields.put("assignee", Map.of("name", jiraIssues.getAssignee()));
      }

      issue.put("fields", fields);

      // Cấu hình request
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("Authorization", "Bearer " + jiraBearerToken);
      HttpEntity<Map<String, Object>> request = new HttpEntity<>(issue, headers);

      // Gửi request tạo Task
      ResponseEntity<String> response =
          restTemplate.exchange(jiraApiUrl, HttpMethod.POST, request, String.class);

      if (response.getStatusCode() != HttpStatus.CREATED) {
        log.error("Error creating Task: " + response.getStatusCode());
        return null;
      }

      // Lấy issueKey từ response
      ObjectMapper objectMapper = new ObjectMapper();
      JsonNode jsonResponse = objectMapper.readTree(response.getBody());
      String taskKey = jsonResponse.has("key") ? jsonResponse.get("key").asText() : null;

      // Nếu có Story, liên kết Task với Story
      if (taskKey != null && jiraIssues.getIssueKey() != null) {
        linkTaskToStory(taskKey, jiraIssues.getIssueKey(), "Relates");
      }

      return taskKey;
    } catch (Exception e) {
      e.printStackTrace();
      return null;
    }
  }

  public void linkTaskToStory(String taskKey, String storyKey, String linkType) {
    System.out.println("STARTING LINK TASK TO STORY");
    try {
      Map<String, Object> issueLink = new HashMap<>();
      issueLink.put(
          "type", Map.of("name", linkType)); // Kiểu liên kết: "Relates", "Duplicate", "Blocks"
      issueLink.put("inwardIssue", Map.of("key", storyKey));
      issueLink.put("outwardIssue", Map.of("key", taskKey));

      // Nếu muốn thêm comment khi liên kết, thêm vào đây
      Map<String, Object> comment = new HashMap<>();
      comment.put("body", "This Task is related to the Story.");
      issueLink.put("comment", comment);

      // Cấu hình request
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("Authorization", "Bearer " + jiraBearerToken);
      HttpEntity<Map<String, Object>> request = new HttpEntity<>(issueLink, headers);

      // Gửi request tạo liên kết
      String issueLinkUrl = jiraApiUrl + "Link";
      ResponseEntity<String> response =
          restTemplate.exchange(issueLinkUrl, HttpMethod.POST, request, String.class);

      if (response.getStatusCode() != HttpStatus.CREATED) {
        log.error("Error linking Task to Story: " + response.getStatusCode());
      } else {
        log.info("Successfully linked Task " + taskKey + " to Story " + storyKey);
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  public String createJiraTaskVer2(
      String projectKey,
      String summary,
      String description,
      String assigneeName,
      String linkedIssueKey,
      String typeLinkIssue,
      String priority)
      throws JiraApiException { // Ném ra custom exception

    Map<String, Object> fields = new HashMap<>();
    fields.put("project", Map.of("key", projectKey));
    fields.put("summary", summary);
    fields.put("description", description);
    fields.put("issuetype", Map.of("name", "Task"));

    if (assigneeName != null && !assigneeName.isEmpty()) {
      fields.put("assignee", Map.of("name", assigneeName));
    }
    if (priority != null && !priority.isEmpty()) {
      fields.put("priority", Map.of("name", priority));
    }

    Map<String, Object> body = Map.of("fields", fields);

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("Authorization", "Bearer " + jiraBearerToken);
    HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

    try {
      log.info("Requesting Jira task creation for project {}", projectKey);
      ResponseEntity<String> response =
          restTemplate.exchange(jiraApiUrl, HttpMethod.POST, entity, String.class);

      if (response.getStatusCode() == HttpStatus.CREATED) {
        JsonNode jsonResponse = objectMapper.readTree(response.getBody());
        String taskKey = jsonResponse.has("key") ? jsonResponse.get("key").asText() : null;

        if (taskKey == null) {
          throw new JiraApiException("Jira API returned 201 CREATED but no issue key was found.");
        }

        if (linkedIssueKey != null) {
          linkTaskToStory(taskKey, linkedIssueKey, typeLinkIssue);
        }
        return taskKey;
      } else {
        log.error(
            "Error creating Jira Task: Status {}, Body {}",
            response.getStatusCode(),
            response.getBody());
        throw new JiraApiException(
            "Failed to create Jira issue. Status: "
                + response.getStatusCode()
                + ", Body: "
                + response.getBody());
      }
    } catch (RestClientException | JsonProcessingException e) {
      log.error("Exception occurred while calling Jira API", e);
      throw new JiraApiException(
          "An error occurred while communicating with Jira: " + e.getMessage(), e);
    }
  }

  public boolean updateIssueCustomFields(String issueKey, String customFieldId, String username) {
    log.info("STARTING UPDATE ISSUE CUSTOM FIELDS FOR: {}", issueKey);
    try {
      // Tạo payload fields
      Map<String, Object> fields = new HashMap<>();
      if (username != null && !username.isEmpty()) {
        Map<String, Object> userObject = new HashMap<>();
        userObject.put("name", username);
        fields.put(customFieldId, userObject);
      }

      // Gói fields vào issue object
      Map<String, Object> issue = new HashMap<>();
      issue.put("fields", fields);
      ObjectMapper objectMapper = new ObjectMapper();
      String payload = objectMapper.writeValueAsString(issue);
      log.info("Payload for updating issue: {}", payload); // In ra payload
      // Cấu hình request
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("Authorization", "Bearer " + jiraBearerToken);

      HttpEntity<Map<String, Object>> request = new HttpEntity<>(issue, headers);

      // Gửi request PATCH
      String updateUrl = jiraApiUrl + "/" + issueKey;
      ResponseEntity<String> response =
          restTemplate.exchange(updateUrl, HttpMethod.PUT, request, String.class);

      if (response.getStatusCode().is2xxSuccessful()) {
        log.info("Successfully updated custom fields for issue {}", issueKey);
        return true;
      } else {
        log.error(
            "Failed to update issue. Status: {}, Body: {}",
            response.getStatusCode(),
            response.getBody());
        return false;
      }
    } catch (Exception e) {
      throw new RuntimeException("Exception occurred in assignValueForCustomFieldApprover", e);
    }
  }

  public boolean updateIssueCustomFieldsGroupForAutoApprove(
      String issueKey, String customFieldId, String username) {
    log.info("STARTING UPDATE ISSUE CUSTOM FIELDS FOR AUTO APPROVE BY ADMIN: {}", issueKey);
    try {
      Map<String, Object> fields = new HashMap<>();
      List<Map<String, Object>> users = new ArrayList<>();
      Map<String, Object> userObject = new HashMap<>();
      userObject.put("name", username);
      users.add(userObject);
      Map<String, Object> defaultUser = new HashMap<>();
      defaultUser.put("name", dayoffConfig.getAdminApprove());
      users.add(defaultUser);
      fields.put(customFieldId, users);
      Map<String, Object> issue = new HashMap<>();
      issue.put("fields", fields);
      ObjectMapper objectMapper = new ObjectMapper();
      String payload = objectMapper.writeValueAsString(issue);
      log.info("Payload for updating issue: {}", payload);
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("Authorization", "Bearer " + jiraBearerToken);

      HttpEntity<Map<String, Object>> request = new HttpEntity<>(issue, headers);

      String updateUrl = jiraApiUrl + "/" + issueKey;
      ResponseEntity<String> response =
          restTemplate.exchange(updateUrl, HttpMethod.PUT, request, String.class);

      if (response.getStatusCode().is2xxSuccessful()) {
        log.info("Successfully updated custom fields for issue {}", issueKey);
        return true;
      } else {
        log.error(
            "Failed to update issue. Status: {}, Body: {}",
            response.getStatusCode(),
            response.getBody());
        return false;
      }
    } catch (Exception e) {
      throw new RuntimeException("Exception occurred in assignValueForCustomFieldApprover", e);
    }
  }

  public boolean updateIssueCustomFieldsGroupWithoutAutoApprove(
      String issueKey, String customFieldId, String username) {
    log.info("STARTING UPDATE ISSUE CUSTOM FIELDS WITHOUT AUTO APPROVE: {}", issueKey);
    try {
      Map<String, Object> fields = new HashMap<>();
      List<Map<String, Object>> users = new ArrayList<>();
      Map<String, Object> userObject = new HashMap<>();
      userObject.put("name", username);
      users.add(userObject);
      fields.put(customFieldId, users);
      Map<String, Object> issue = new HashMap<>();
      issue.put("fields", fields);
      ObjectMapper objectMapper = new ObjectMapper();
      String payload = objectMapper.writeValueAsString(issue);
      log.info("Payload for updating issue: {}", payload); // In ra payload
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("Authorization", "Bearer " + jiraBearerToken);

      HttpEntity<Map<String, Object>> request = new HttpEntity<>(issue, headers);

      String updateUrl = jiraApiUrl + "/" + issueKey;
      ResponseEntity<String> response =
          restTemplate.exchange(updateUrl, HttpMethod.PUT, request, String.class);

      if (response.getStatusCode().is2xxSuccessful()) {
        log.info("Successfully updated custom fields for issue {}", issueKey);
        return true;
      } else {
        log.error(
            "Failed to update issue. Status: {}, Body: {}",
            response.getStatusCode(),
            response.getBody());
        return false;
      }
    } catch (Exception e) {
      throw new RuntimeException(
          "Exception occurred in updateIssueCustomFieldsGroupWithoutAutoApprove", e);
    }
  }

  public String getAccountIdFromUsername(String username) {
    try {
      String url = jiraConfig.getBaseUrl() + "/rest/api/3/user/search?query=" + username;

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("Authorization", "Bearer " + jiraBearerToken);

      HttpEntity<Void> entity = new HttpEntity<>(headers);

      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.GET, entity, String.class);

      if (response.getStatusCode().is2xxSuccessful()) {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(response.getBody());
        if (root.isArray() && root.size() > 0) {
          return root.get(0).get("accountId").asText(); // accountId đầu tiên
        }
      } else {
        log.warn(
            "Failed to get accountId for username {} - status: {}",
            username,
            response.getStatusCode());
      }
    } catch (Exception e) {
      log.error("Error fetching accountId for username: {}", username, e);
    }
    return null;
  }

  public boolean updateIssueTextCustomField(
      String issueKey, String customFieldId, String fieldValue) {
    log.info("STARTING UPDATE TEXT CUSTOM FIELD [{}] FOR ISSUE: {}", customFieldId, issueKey);
    try {
      // Tạo payload cho field
      Map<String, Object> fields = new HashMap<>();
      fields.put(customFieldId, fieldValue);

      // Gói fields vào issue object
      Map<String, Object> issue = new HashMap<>();
      issue.put("fields", fields);

      log.info("Payload: {}", new ObjectMapper().writeValueAsString(issue));

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("Authorization", "Bearer " + jiraBearerToken);

      HttpEntity<Map<String, Object>> request = new HttpEntity<>(issue, headers);

      String url = jiraApiUrl + "/" + issueKey;

      // Gửi request
      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.PUT, request, String.class);

      log.info("Update response status: {}", response.getStatusCode());
      return response.getStatusCode().is2xxSuccessful();
    } catch (Exception e) {
      log.error("Error updating text custom field for issue {}: {}", issueKey, e.getMessage(), e);
      return false;
    }
  }

  public String getIssueCustomFieldValue(String issueKey, String customFieldId) {
    try {
      String url = jiraApiUrl + "/" + issueKey + "?fields=" + customFieldId;

      HttpHeaders headers = new HttpHeaders();
      headers.set("Authorization", "Bearer " + jiraBearerToken);
      headers.set("Accept", MediaType.APPLICATION_JSON_VALUE);

      HttpEntity<Void> request = new HttpEntity<>(headers);

      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.GET, request, String.class);

      if (response.getStatusCode().is2xxSuccessful()) {
        String responseBody = response.getBody();

        // Dùng Jackson để parse JSON
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(responseBody);
        JsonNode fieldValueNode = root.path("fields").path(customFieldId);

        // Trả về giá trị nếu tồn tại
        if (!fieldValueNode.isMissingNode() && !fieldValueNode.isNull()) {
          return fieldValueNode.asText();
        } else {
          log.warn("Custom field '{}' not found in response", customFieldId);
          return null;
        }
      } else {
        log.error("Failed to get issue: {}, status: {}", issueKey, response.getStatusCode());
        return null;
      }

    } catch (Exception e) {
      log.error("Exception while getting custom field value: {}", e.getMessage(), e);
      return null;
    }
  }

  public void answerApproval(String issueKey, String approvalId) {
    log.info("ANSWERING APPROVAL [{}] FOR ISSUE: {}, DECISION: {}", approvalId, issueKey);
    try {
      HttpHeaders headers = new HttpHeaders();
      headers.set("Authorization", "Bearer " + jiraBearerToken);
      headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
      headers.set("X-ExperimentalApi", "opt-in");

      Map<String, String> payload = new HashMap<>();
      payload.put("decision", "approve");

      HttpEntity<Map<String, String>> request = new HttpEntity<>(payload, headers);

      String url =
          jiraConfig.getBaseUrl()
              + "/rest/servicedeskapi/request/"
              + issueKey
              + "/approval/"
              + approvalId;

      // Gửi PUT request
      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.POST, request, String.class);

      log.info("Approval response status: {}", response.getStatusCode());
    } catch (Exception e) {
      log.error("Error answering approval for issue {}: {}", issueKey, e.getMessage(), e);
    }
  }

  public String getApprovalId(String issueKey) {
    log.info("FETCHING APPROVAL ID FOR ISSUE: {}", issueKey);
    try {
      HttpHeaders headers = new HttpHeaders();
      headers.set("Authorization", "Bearer " + jiraBearerToken);
      headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
      headers.set("X-ExperimentalApi", "opt-in");

      HttpEntity<Void> request = new HttpEntity<>(headers);

      String url =
          jiraConfig.getBaseUrl() + "/rest/servicedeskapi/request/" + issueKey + "/approval";

      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.GET, request, String.class);

      if (!response.getStatusCode().is2xxSuccessful()) {
        throw new RuntimeException(
            "Failed to fetch approvals. Status: " + response.getStatusCode());
      }

      String responseBody = response.getBody();
      ObjectMapper objectMapper = new ObjectMapper();
      JsonNode root = objectMapper.readTree(responseBody);
      JsonNode values = root.get("values");

      if (values != null && values.isArray()) {
        for (JsonNode approval : values) {
          String finalDecision = approval.get("finalDecision").asText();
          boolean canAnswerApproval = approval.get("canAnswerApproval").asBoolean();

          if ("pending".equalsIgnoreCase(finalDecision) && canAnswerApproval) {
            String approvalId = approval.get("id").asText();
            log.info("Found approval ID: {}", approvalId);
            return approvalId;
          }
        }
      }

      throw new RuntimeException("No pending approval found for issue " + issueKey);
    } catch (Exception e) {
      log.error("Error fetching approval ID for issue {}: {}", issueKey, e.getMessage(), e);
      throw new RuntimeException("Failed to get approval ID for issue: " + issueKey, e);
    }
  }

  public Map<String, Boolean> getSlaBreaches(String issueKey) {
    log.info("FETCHING SLA INFORMATION FOR ISSUE: {}", issueKey);
    Map<String, Boolean> slaBreaches = new HashMap<>();

    try {
      HttpHeaders headers = new HttpHeaders();
      headers.set("Authorization", "Bearer " + jiraBearerToken);
      headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));

      HttpEntity<Void> request = new HttpEntity<>(headers);

      String url = jiraConfig.getBaseUrl() + "/rest/servicedeskapi/request/" + issueKey + "/sla";

      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.GET, request, String.class);

      if (!response.getStatusCode().is2xxSuccessful()) {
        throw new RuntimeException("Failed to fetch SLA info. Status: " + response.getStatusCode());
      }

      String responseBody = response.getBody();
      ObjectMapper objectMapper = new ObjectMapper();
      JsonNode root = objectMapper.readTree(responseBody);
      JsonNode values = root.get("values");
      log.info("SLA info values  {}", values);

      if (values != null && values.isArray()) {
        for (JsonNode sla : values) {
          String name = sla.get("name").asText();
          Boolean breached = null;

          // Ưu tiên ongoingCycle nếu có
          JsonNode ongoingCycle = sla.get("ongoingCycle");
          if (ongoingCycle != null && ongoingCycle.has("breached")) {
            breached = ongoingCycle.get("breached").asBoolean();
          } else {
            // Nếu không có ongoingCycle, kiểm tra completedCycles
            JsonNode completedCycles = sla.get("completedCycles");
            if (completedCycles != null
                && completedCycles.isArray()
                && completedCycles.size() > 0) {
              JsonNode lastCycle = completedCycles.get(completedCycles.size() - 1);
              if (lastCycle.has("breached")) {
                breached = lastCycle.get("breached").asBoolean();
              }
            }
          }

          slaBreaches.put(name, breached);
        }
      }

      return slaBreaches;

    } catch (Exception e) {
      log.error("Error fetching SLA info for issue {}: {}", issueKey, e.getMessage(), e);
      throw new RuntimeException("Failed to fetch SLA info for issue: " + issueKey, e);
    }
  }

  public JsonNode getIssueDetails(String issueKey) {
    System.out.println("STARTING GET ISSUE DETAILS: " + issueKey);
    try {
      String url = jiraApiUrl + "/" + issueKey;

      HttpHeaders headers = new HttpHeaders();
      headers.set("Authorization", "Bearer " + jiraBearerToken);
      headers.setContentType(MediaType.APPLICATION_JSON);

      HttpEntity<Void> request = new HttpEntity<>(headers);

      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.GET, request, String.class);

      if (response.getStatusCode() == HttpStatus.OK) {
        ObjectMapper objectMapper = new ObjectMapper();
        return objectMapper.readTree(response.getBody());
      } else {
        log.error("Error fetching issue details: " + response.getStatusCode());
      }
    } catch (Exception e) {
      log.error("Exception while getting issue details", e);
    }

    return null;
  }

  public JsonNode searchIssuesByJql(String jql, List<String> fields, int startAt, int maxResults)
      throws JiraApiException {
    log.info("Bắt đầu tìm kiếm Jira với JQL: {}", jql);
    if (jql == null || jql.trim().isEmpty()) {
      throw new IllegalArgumentException("JQL query không được để trống.");
    }
    Map<String, Object> requestBody = new HashMap<>();
    requestBody.put("jql", jql);
    requestBody.put("startAt", Math.max(startAt, 0));
    requestBody.put("maxResults", maxResults > 0 ? maxResults : 50);
    if (fields == null || fields.isEmpty()) {
      requestBody.put("fields", Arrays.asList("key", "summary", "status", "issuetype"));
    } else {
      requestBody.put("fields", fields);
    }
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("Authorization", "Bearer " + jiraBearerToken);

    HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
    String searchUrl = jiraConfig.getBaseUrl() + "/rest/api/2/search";
    try {
      ResponseEntity<String> response =
          restTemplate.exchange(searchUrl, HttpMethod.POST, entity, String.class);

      if (response.getStatusCode() == HttpStatus.OK) {
        JsonNode responseJson = objectMapper.readTree(response.getBody());
        log.info(
            "Tìm kiếm thành công, tìm thấy {} issue. {}",
            responseJson.path("total").asInt(),
            responseJson);
        return responseJson;
      } else {
        String errorMsg =
            String.format(
                "Lỗi khi tìm kiếm Jira. Status: %s, Body: %s",
                response.getStatusCode(), response.getBody());
        log.error(errorMsg);
        throw new JiraApiException(errorMsg);
      }
    } catch (RestClientException | JsonProcessingException e) {
      log.error("Exception khi gọi API tìm kiếm của Jira", e);
      throw new JiraApiException("Có lỗi xảy ra khi giao tiếp với Jira: " + e.getMessage(), e);
    }
  }
}
