package com.sonet.bpm.client;

import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
public class SoarClient {
  private final RestTemplate restTemplate = new RestTemplate();

  @Value("${soar.url}")
  private String soarUrl;

  public void swapIncidentUser(
      String id,
      String token,
      String username,
      String departmentCode,
      String reason,
      String tenancyCode) {

    Map<String, Object> requestBody = new HashMap<>();
    requestBody.put("username", username);
    requestBody.put("department_code", departmentCode);
    requestBody.put("reason", reason);
    requestBody.put("tenancy_code", tenancyCode);
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("token", token);
    log.info(
        "🔁 Send request swap user with case_id: {}, Body: {}, Headers: {}",
        id,
        requestBody,
        headers);
    HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
    String url = soarUrl + "/api/camunda/cases/swap-user/" + id;
    log.info("🔁 Send request swap user with soarUrl: {}", url);
    try {
      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.PUT, requestEntity, String.class);

      if (response.getStatusCode() == HttpStatus.OK) {
        log.info("✅ Swap user successfully.");
      } else {
        throw new RuntimeException("❌ API swap-user unexpectation : " + response.getStatusCode());
      }
    } catch (RestClientException e) {
      throw new RuntimeException("❌ Error when call API swap-user: " + e.getMessage(), e);
    }
  }

  public void updateCase(
      String id, String token, String catalogTypeCode, String username, String tenancyCode) {

    Map<String, Object> fields = new HashMap<>();
    fields.put("catalog_type_code", catalogTypeCode);
    fields.put("username", username);
    fields.put("tenancy_code", tenancyCode);

    Map<String, Object> requestBody = new HashMap<>();
    requestBody.put("fields", fields);

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("token", token);

    log.info(
        "🔁 Send request update case with id: {}, Body: {}, Headers: {}", id, requestBody, headers);

    HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
    String url = soarUrl + "/api/camunda/cases/" + id;
    log.info("🔁 Send request update case to URL: {}", url);

    try {
      ResponseEntity<String> response =
          restTemplate.exchange(url, HttpMethod.PUT, requestEntity, String.class);

      if (response.getStatusCode() == HttpStatus.OK) {
        log.info("✅ Update case successfully.");
      } else {
        throw new RuntimeException(
            "❌ API update-case unexpected response: " + response.getStatusCode());
      }
    } catch (RestClientException e) {
      throw new RuntimeException("❌ Error when calling API update-case: " + e.getMessage(), e);
    }
  }
}
