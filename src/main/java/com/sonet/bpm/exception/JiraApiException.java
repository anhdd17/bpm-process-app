package com.sonet.bpm.exception;

public class JiraApiException extends Exception {
  public JiraApiException(String message) {
    super(message);
  }

  public JiraApiException(String message, Throwable cause) {
    super(message, cause);
  }
}
