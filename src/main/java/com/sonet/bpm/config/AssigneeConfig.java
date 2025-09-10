package com.sonet.bpm.config;

import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssigneeConfig implements Serializable {
  private String assignee;
  private String workCode;
}
