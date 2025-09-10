package com.sonet.bpm.dto.jira;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ItemsDto {
  private String fromString;
  private String to;
  private String toString;
  private String field;
}
