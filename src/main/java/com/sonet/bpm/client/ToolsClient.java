package com.sonet.bpm.client;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@Slf4j
public class ToolsClient {

  @Value("${URL_API_TOOLS:http://localhost:9091/api}")
  private String urlApiTools;

  public String callGeneratePdfAndEncodeBase64(
      String templateName, Object textValues, Object tableValues) {
    if (templateName == null || textValues == null || tableValues == null) {
      throw new IllegalArgumentException("Missing one of: templateName, textValues, tableValues");
    }
    // Chuẩn bị payload
    Map<String, Object> requestPayload = new HashMap<>();
    requestPayload.put("templateName", templateName);
    requestPayload.put("textValues", textValues);
    requestPayload.put("tableValues", tableValues);
    // Header
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestPayload, headers);
    // Gọi API
    RestTemplate restTemplate = new RestTemplate();
    ResponseEntity<byte[]> response =
        restTemplate.exchange(
            urlApiTools + "/docx/generate-pdf", HttpMethod.POST, entity, byte[].class);
    if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
      return Base64.getEncoder().encodeToString(response.getBody());
    } else {
      throw new RuntimeException(
          "Failed to generate PDF. Status code: " + response.getStatusCode());
    }
  }
}
