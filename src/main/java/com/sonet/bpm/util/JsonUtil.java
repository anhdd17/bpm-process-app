package com.sonet.bpm.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.client.RestClient;
import com.sonet.bpm.config.AssigneeConfig;
import com.sonet.bpm.dto.ApproverResult;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class JsonUtil {

  @Autowired private RestClient restClient;
  private static final ObjectMapper objectMapper = new ObjectMapper();

  public static String convertObjectToString(Object object) {
    try {
      ObjectMapper objectMapper = new ObjectMapper();
      return objectMapper.writeValueAsString(object);
    } catch (JsonProcessingException exp) {
      log.info("ERROR: %s", exp.getMessage());
      return null;
    }
  }

  public static List<AssigneeConfig> convertObjectToArray(List<Map> objects) {
    try {
      ObjectMapper objectMapper = new ObjectMapper();
      log.info("json {}", objects.toString());
      List<AssigneeConfig> myArray = new ArrayList<AssigneeConfig>();
      for (Map object : objects) {
        AssigneeConfig assigneeConfig = objectMapper.convertValue(object, AssigneeConfig.class);
        myArray.add(assigneeConfig);
      }
      if (CollectionUtils.isEmpty(myArray)) {
        return new ArrayList<AssigneeConfig>();
      }
      return myArray;
    } catch (Exception exp) {
      log.info("ERROR: {}", exp.getMessage());
      return new ArrayList<AssigneeConfig>();
    }
  }

  public static List<String> convertStringToArray(String strObject) {
    try {
      ObjectMapper objectMapper = new ObjectMapper();
      log.info("json {}", strObject);
      List<String> convertedArray =
          objectMapper.readValue(strObject, new TypeReference<List<String>>() {});
      if (CollectionUtils.isEmpty(convertedArray)) {
        return new ArrayList<String>();
      }
      return convertedArray;
    } catch (Exception exp) {
      log.info("ERROR: {}", exp.getMessage());
      return new ArrayList<String>();
    }
  }

  public static List<ApproverResult> convertApprovalObjectToArray(String object) {
    try {
      ObjectMapper objectMapper = new ObjectMapper();
      log.info("json {}", object);
      List<ApproverResult> myArray =
          objectMapper.readValue(object, new TypeReference<List<ApproverResult>>() {});
      if (CollectionUtils.isEmpty(myArray)) {
        return new ArrayList<ApproverResult>();
      }
      return myArray;
    } catch (Exception exp) {
      log.info("ERROR: {}", exp.getMessage());
      return new ArrayList<ApproverResult>();
    }
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> getMap(Map<String, Object> map, String key) {
    Object val = map != null ? map.get(key) : null;
    return val instanceof Map ? (Map<String, Object>) val : Collections.emptyMap();
  }

  @SuppressWarnings("unchecked")
  public static List<Object> getList(Map<String, Object> map, String key) {
    Object val = map != null ? map.get(key) : null;
    return val instanceof List ? (List<Object>) val : Collections.emptyList();
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> asMap(Object obj) {
    return obj instanceof Map ? (Map<String, Object>) obj : Collections.emptyMap();
  }

  public static String asString(Object obj) {
    return obj != null ? obj.toString() : null;
  }

  public <T> T parse(Object source, Class<T> clazz) throws JsonProcessingException {
    if (source instanceof String json) {
      return objectMapper.readValue(json, clazz);
    } else if (source instanceof Map<?, ?> map) {
      return objectMapper.convertValue(map, clazz);
    } else {
      throw new IllegalArgumentException("Unsupported type for parsing: " + source);
    }
  }
}
