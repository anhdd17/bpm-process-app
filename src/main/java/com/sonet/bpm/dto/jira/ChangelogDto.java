package com.sonet.bpm.dto.jira;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.*;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChangelogDto {
  private String id;
  private ArrayList<ItemsDto> items;

  public List<ItemsDto> getItems() {
    return items;
  }
}
