package com.sonet.bpm.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

@Slf4j
public class LoggingInterceptor implements ClientHttpRequestInterceptor {

  @Override
  public ClientHttpResponse intercept(
      HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {

    logRequest(request, body);
    ClientHttpResponse response = execution.execute(request, body);
    logResponse(response);
    return response;
  }

  private void logRequest(HttpRequest request, byte[] body) {
    log.info("====== [HTTP Request] ======");
    log.info("➡️ URI: {}", request.getURI());
    log.info("➡️ Method: {}", request.getMethod());
    log.info("➡️ Headers: {}", request.getHeaders());
    log.info("➡️ Body: {}", new String(body, StandardCharsets.UTF_8));
  }

  private void logResponse(ClientHttpResponse response) throws IOException {
    StringBuilder inputStringBuilder = new StringBuilder();
    try (BufferedReader bufferedReader =
        new BufferedReader(new InputStreamReader(response.getBody(), StandardCharsets.UTF_8))) {
      String line;
      while ((line = bufferedReader.readLine()) != null) {
        inputStringBuilder.append(line);
      }
    }

    log.info("====== [HTTP Response] ======");
    log.info("✅ Status Code: {}", response.getStatusCode());
    log.info("✅ Status Text: {}", response.getStatusText());
    log.info("✅ Headers: {}", response.getHeaders());
    log.info("✅ Body: {}", inputStringBuilder.toString());
  }
}
