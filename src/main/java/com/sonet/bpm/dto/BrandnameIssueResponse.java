package com.sonet.bpm.dto;

import lombok.Data;

@Data
public class BrandnameIssueResponse {
  private String message;
  private String transactionHash;
  private String walletAddress;
  private String qrcodeBase64;
  private String verificationUrl;
}
