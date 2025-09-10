package com.sonet.bpm.config;

import java.io.Serializable;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Slf4j
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ConfigurationProperties(prefix = "change-config") // Đặt prefix của cấu hình
@Component
public class ChangeConfig implements Serializable {
  private String projectId;
  private String formId;
  private String processDefinitionId;
  private String kafkaGroup;
  private String kafkaTopic;
  private List<String> lsIssuesTypeSupported;
  private List<IssueEventConfig> lsIssueEventConfig;
}
