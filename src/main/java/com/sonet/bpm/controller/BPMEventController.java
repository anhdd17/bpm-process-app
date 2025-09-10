package com.sonet.bpm.controller;

import com.sonet.bpm.service.HookService;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/")
public class BPMEventController {
  @Autowired private HookService hookService;

  @PostMapping("/process")
  public ResponseEntity<String> processWebhook(@RequestBody Map<String, Object> payload) {
    log.info("📩 Processing Jira webhook payload in CAMUNDA integration app: {}", payload);
    hookService.processJiraWebhookIssues(payload);
    return ResponseEntity.ok("✅ Webhook processed successfully");
  }

  @PostMapping("/soar-process")
  public ResponseEntity<String> processWebhookSoar(@RequestBody Map<String, Object> payload) {
    log.info("📩 Processing SOAR webhook payload in CAMUNDA integration app: {}", payload);
    hookService.processSoarWebhookIssues(payload);
    return ResponseEntity.ok("✅ Webhook processed successfully");
  }
}
