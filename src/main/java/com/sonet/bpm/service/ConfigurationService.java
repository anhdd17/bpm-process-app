package com.sonet.bpm.service;

import com.sonet.bpm.config.ChangeConfig;
import com.sonet.bpm.config.IssueEventConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ConfigurationService {
  private final ChangeConfig changeConfig;

  public ConfigurationService(ChangeConfig changeConfig) {
    this.changeConfig = changeConfig;
  }

  public void validateProjectConfiguration(String projectId) {
    if (changeConfig == null || changeConfig.getProjectId() == null) {
      log.error("ChangeConfiguration is not initialized or missing projectId");
      throw new IllegalStateException("Project configuration is missing.");
    }
    if (!changeConfig.getProjectId().equals(projectId)) {
      log.warn("Project ID {} is not configured in ChangeConfiguration", projectId);
      throw new IllegalArgumentException("Project ID is not supported: " + projectId);
    }
    log.info("Project ID {} is valid and configured.", projectId);
  }

  public void validateIssuesTypeConfiguration(String issueType) {
    if (changeConfig.getLsIssuesTypeSupported() == null
        || !changeConfig.getLsIssuesTypeSupported().contains(issueType)) {
      throw new RuntimeException("Unsupported issue type: " + issueType);
    }
  }

  public boolean isValidIssueEvent(String workingType, String issueStatus) {
    return changeConfig.getLsIssueEventConfig().stream()
        .anyMatch(
            config ->
                config.getIssueType().equals(workingType)
                    && config.getIssueStatus().contains(issueStatus));
  }

  public String getEventNameMapping(String workingType, String issueStatus) {
    if (changeConfig == null || changeConfig.getLsIssueEventConfig() == null) {
      return "DEFAULT_EVENT";
    }

    for (IssueEventConfig config : changeConfig.getLsIssueEventConfig()) {
      if (config.getIssueType().equalsIgnoreCase(workingType)
          && config.getIssueStatus().contains(issueStatus)) {
        return config.getEventName();
      }
    }

    return "DEFAULT_EVENT";
  }

  public String getActionType(String issueType) {
    if (changeConfig == null || changeConfig.getLsIssueEventConfig() == null) {
      return "unknown";
    }
    return changeConfig.getLsIssueEventConfig().stream()
        .filter(config -> config.getIssueType().equalsIgnoreCase(issueType))
        .map(IssueEventConfig::getActionType)
        .findFirst()
        .orElse("unknown");
  }
}
