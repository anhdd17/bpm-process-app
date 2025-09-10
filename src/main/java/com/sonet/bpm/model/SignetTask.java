package com.sonet.bpm.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "signet_task")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignetTask {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "signet_task_id")
  private String signetTaskId;

  @Column(name = "payload", columnDefinition = "TEXT")
  private String variables;

  @Column(name = "process_instance_key")
  private String processInstanceKey;

  @Column(name = "task_definition_id")
  private String taskDefinitionId;

  @Column(name = "created_at")
  @Builder.Default
  private LocalDateTime createdAt = LocalDateTime.now();
}
