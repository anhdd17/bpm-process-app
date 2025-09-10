package com.sonet.bpm.dto;

import java.io.Serializable;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JiraIssues implements Serializable {
  private String summary;
  private String description;
  private String parentIssueKey;
  private String assignee;
  private String workCode;
  private String processsInstanceId;
  private String issueKey;
}
