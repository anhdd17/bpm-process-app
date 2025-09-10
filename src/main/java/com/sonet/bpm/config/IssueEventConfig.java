package com.sonet.bpm.config;

import java.io.Serializable;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Getter
@Setter
@Slf4j
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class IssueEventConfig implements Serializable {
  private String issueType;
  private String eventName;
  private String actionType;
  private String correlationBuilder = "DEFAULT";
  private List<String> issueStatus;
}
