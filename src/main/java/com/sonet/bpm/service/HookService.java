package com.sonet.bpm.service;

import com.sonet.bpm.config.ChangeConfig;
import com.sonet.bpm.config.CommonVariables;
import com.sonet.bpm.config.DayoffConfig;
import com.sonet.bpm.util.JsonUtil;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@AllArgsConstructor
public class HookService {

  @Autowired private DayoffConfig dayoffConfig;
  @Autowired ChangeConfig changeConfig;

  private final SoarService soarService;
  private final ChangeManagementService changeManagementService;
  private final DayoffService dayoffService;
  private final ConfigurationService configurationService;
  private final JsonUtil jsonUtil;

  public void processJiraWebhookIssues(Map<String, Object> issuesPayload) {
    if (issuesPayload == null || issuesPayload.isEmpty()) {
      log.warn("Issue payload is empty or invalid");
      return;
    }
    String projectId = (String) issuesPayload.get(CommonVariables.JIRA_PROJECT_ID);
    String issueId = (String) issuesPayload.get(CommonVariables.JIRA_ISSUE_ID);
    String parentIssueId = (String) issuesPayload.get(CommonVariables.JIRA_PARENT_ISSUE_ID);
    String issueStatus = (String) issuesPayload.get(CommonVariables.JIRA_ISSUE_STATUS);
    String workingType = (String) issuesPayload.get(CommonVariables.JIRA_WORK_STEP);
    String webhookEvent = (String) issuesPayload.get(CommonVariables.WEBHOOK_EVENT);
    String commandRestart = (String) issuesPayload.getOrDefault("commandRestart", "");

    if (projectId.toLowerCase().equalsIgnoreCase(dayoffConfig.getProjectId())) {
      dayoffService.processBusinessForDayoffProcess(
          issueId, webhookEvent, issuesPayload, commandRestart);
      log.info("Processing Jira Service SHR ok {}", issuesPayload);
    } else if (projectId.toLowerCase().equalsIgnoreCase(changeConfig.getProjectId())) {
      configurationService.validateProjectConfiguration(projectId);
      configurationService.validateIssuesTypeConfiguration(workingType);
      changeManagementService.processBusinessForChangeProcess(
          workingType, projectId, issueId, parentIssueId, issueStatus, issuesPayload);
    }
  }

  public void processSoarWebhookIssues(Map<String, Object> issuesPayload) {
    if (issuesPayload == null || issuesPayload.isEmpty()) {
      log.warn("Issue payload is empty or invalid");
      return;
    }
    //    String event_code = (String) issuesPayload.get("event_code");
    log.info("📥 [SOAR processSoarWebhookIssues payload values]: {}", issuesPayload);
    soarService.processBusinessForSoarProcess(issuesPayload);
  }
}
