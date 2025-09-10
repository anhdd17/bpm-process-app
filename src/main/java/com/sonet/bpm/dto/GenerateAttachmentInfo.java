package com.sonet.bpm.dto;

public record GenerateAttachmentInfo(
    String isGenerate, String fileName, String useNextCloud, String taskDefinition) {
  public boolean shouldGeneratePdf() {
    return "yes".equalsIgnoreCase(isGenerate) && "yes".equalsIgnoreCase(useNextCloud);
  }

  public String taskDefinition() {
    return taskDefinition;
  }

  public String fileName() {
    return fileName;
  }
}
