package com.sonet.bpm.service;

import java.util.*;
import java.util.HashMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class KafkaConsumerService {
  @Autowired private SignetTaskService signetTaskService;
  @Autowired private HookSignetTaskService hookSignetTaskService;

  @KafkaListener(
      topics = "#{@signetTaskConfig.apis['project-ldtt4'].kafkaTopic}",
      groupId = "#{@signetTaskConfig.apis['project-ldtt4'].kafkaGroup}",
      containerFactory = "kafkaListenerContainerFactory")
  public void consume(ConsumerRecord<String, HashMap<String, Object>> record) {
    log.info("📥 Received message: {}, Value = {}", record.key(), record.value());
    try {
      Map<String, String> signetPayload =
          signetTaskService.extractStatusChangeWithTaskId(record.value());
      String task_id = signetPayload.getOrDefault("task_id", "task_id_default");
      String old_status_id = signetPayload.getOrDefault("old_status_id", "old_status_id_default");
      String new_status_id = signetPayload.getOrDefault("new_status_id", "new_status_id_default");
      log.info(
          "Processing Signet webhook by calling method with task_id {} old_status_id {} new_status_id {}",
          task_id,
          old_status_id,
          new_status_id);
      hookSignetTaskService.handleStatusTransition(signetPayload);
    } catch (Exception e) {
      log.error("❌ Failed to process Signet webhook", e);
      throw new RuntimeException("Failed to process Signet webhook...", e);
    }
  }
}
