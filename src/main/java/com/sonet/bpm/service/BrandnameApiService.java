package com.sonet.bpm.service;

import com.sonet.bpm.dto.BrandnameIssueRequest;
import com.sonet.bpm.dto.BrandnameIssueResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class BrandnameApiService {

  private final RestTemplate restTemplate;

  @Value("${BLOCKCHAIN_API_URL:http://brandname.lab.ncc.local/api/}")
  private String blockchainApiUrl;

  @Value("${BLOCKCHAIN_API_TOKEN:7PftzoblSp9dASV31ZS1BjmAJbFjOiHg9kpqTBBOWlT5pTmxFMj0KpCVct2fB9Gc}")
  private String blockchainApiToken;

  public BrandnameIssueResponse callIssueApi(BrandnameIssueRequest request) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("Authorization", "Bearer " + blockchainApiToken);

    HttpEntity<BrandnameIssueRequest> entity = new HttpEntity<>(request, headers);

    String url = blockchainApiUrl + "brandname/issue";

    try {
      // 🔹 Log request
      log.info("=== [BrandnameApiService] Calling API ===");
      log.info("URL: {}", url);
      log.info("Headers: {}", headers);
      log.info("Request Body: {}", request);

      ResponseEntity<BrandnameIssueResponse> response =
          restTemplate.exchange(url, HttpMethod.POST, entity, BrandnameIssueResponse.class);

      // 🔹 Log response
      log.info("Status Code: {}", response.getStatusCode());
      log.info("Response Headers: {}", response.getHeaders());

      BrandnameIssueResponse body = response.getBody();
      if (body != null) {
        log.info("Response Body: {}", body);
        log.info("API qrcodeBase64: {}", body.getQrcodeBase64());
        log.info("API verificationUrl: {}", body.getVerificationUrl());
      } else {
        log.warn("API response body is null!");
      }

      return body;

    } catch (Exception ex) {
      log.error("❌ Error calling brandname issue API", ex);
      throw new RuntimeException("Failed to call brandname issue API", ex);
    }
  }
}
