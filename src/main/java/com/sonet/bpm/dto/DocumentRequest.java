package com.sonet.bpm.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DocumentRequest {
  @NotBlank(message = "brandName is required")
  private String brandName;

  @NotBlank(message = "processInstanceKey is required")
  private String processInstanceKey;

  @NotBlank(message = "processDefinitionKey is required")
  private String processDefinitionKey;

  @NotBlank(message = "fileUrl is required")
  private String fileUrl;

  private String referenceNumber;
  private String registerName;
  private String taxCode;
  private String address;
  private String effectiveDate;
}
