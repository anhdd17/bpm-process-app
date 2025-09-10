package com.sonet.bpm.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BrandnameIssueRequest {
  private String registerName;
  private String referenceNumber;
  private String taxCode;
  private String address;
  private String companyName;
}
