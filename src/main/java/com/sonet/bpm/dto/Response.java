package com.sonet.bpm.dto;

import java.io.Serializable;
import java.util.Map;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Getter
public class Response implements Serializable {

  public static final int STATUS_SUCCESS = 0;
  public static final int STATUS_FAILED = 1;
  public static final int STATUS_INPUT_INVALID = 2;
  public static final int STATUS_DATA_NOTFOUND = 3;

  private static final Map<Integer, String> STATUS_MESSAGES =
      Map.of(
          STATUS_SUCCESS,
          "STATUS_SUCCESS",
          STATUS_FAILED,
          "STATUS_FAILED",
          STATUS_INPUT_INVALID,
          "STATUS_INPUT_INVALID",
          STATUS_DATA_NOTFOUND,
          "STATUS_DATA_NOTFOUND");

  private final int status;
  private final String message;
  private final Object result;

  public Response(Object result) {
    this(result, result == null ? STATUS_DATA_NOTFOUND : STATUS_SUCCESS);
  }

  public Response() {
    this.status = STATUS_SUCCESS;
    this.message = STATUS_MESSAGES.get(STATUS_SUCCESS);
    this.result = null;
  }

  public Response(Object result, int status) {
    this.status = status;
    this.result = result;
    this.message = STATUS_MESSAGES.getOrDefault(status, "UNKNOWN_STATUS");
  }

  public Response(Object result, String message) {
    this.status = STATUS_FAILED;
    this.result = result;
    this.message = message;
  }
}
