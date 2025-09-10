package com.sonet.bpm.dto.jira;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class JiraWebhookPayload {
  private String webhookEvent;
  private UserDto user;
  private IssueDto issue;
  private ChangelogDto changelog;
}
