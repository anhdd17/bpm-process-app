package com.sonet.bpm.dto.jira;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FieldsDto {
  private String summary;
  private String description;
  private UserDto assignee;
  private UserDto reporter;
  private StatusDto status;
  private IssueTypeDto issuetype;
  private ProjectDto project;
  private PriorityDto priority;
  private LocalDate dueDate;
}
