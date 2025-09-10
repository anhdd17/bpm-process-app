package com.sonet.bpm.exception;

public class CustomizeException extends RuntimeException {

  public CustomizeException(String message) {
    super(message);
  }

  public CustomizeException(String message, Throwable cause) {
    super(message, cause);
  }
}
