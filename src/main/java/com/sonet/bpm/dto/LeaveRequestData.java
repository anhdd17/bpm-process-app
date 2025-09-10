package com.sonet.bpm.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LeaveRequestData {
  private String employeeName;
  private String assignee;
  private String requestType;
  private String approver;
  private String org;
  private String fromHour;
  private String fromDate;
  private String toHour;
  private String toDate;
  private String offdayNumber;
  private String reason;
  private String status;
  private String slaApprover;
  private String slaHr;
  private String issueKey;
}
