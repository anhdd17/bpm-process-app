package com.sonet.bpm.dto.jira;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class IssueDto {
  private String id;
  private String key;
  private FieldsDto fields;
}
