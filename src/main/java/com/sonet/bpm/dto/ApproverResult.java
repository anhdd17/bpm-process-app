package com.sonet.bpm.dto;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class ApproverResult implements Serializable {
  private String assignee;
  private String approveStatus;
  private String approveNote;

  public ApproverResult() {}
}
