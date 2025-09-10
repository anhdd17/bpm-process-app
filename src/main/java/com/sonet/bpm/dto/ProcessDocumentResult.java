package com.sonet.bpm.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ProcessDocumentResult {
  private final boolean success;
  private final Object data; // Can be List<String> or null
  private final String error; // Optional error message
}
