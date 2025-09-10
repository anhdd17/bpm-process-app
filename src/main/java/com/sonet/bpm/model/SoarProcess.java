package com.sonet.bpm.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// @Data
// @Builder
// @NoArgsConstructor
// @AllArgsConstructor
// @Document(collection = "soar_processes")
// public class SoarProcess {
//  @Id private String id;
//
//  private String caseId;
//  private Map<String, Object> variables;
//  private String processInstanceKey;
//  private String processDefinitionId;
//  @Builder.Default private LocalDateTime createdAt = LocalDateTime.now();
// }

// @Entity
// @Table(name = "issue_process_instances")
// @Data
// @Builder
// @NoArgsConstructor
// @AllArgsConstructor
// public class IssueProcessInstance {
//
//  @jakarta.persistence.Id
//  @GeneratedValue(strategy = GenerationType.IDENTITY)
//  private Long id;
//
//  @Column(name = "issue_key")
//  private String issueKey;
//
//  @Column(name = "issue_status")
//  private String issueStatus;
//
//  @Column(name = "project_key")
//  private String projectKey;
//
//  @Column(name = "process_instance_id")
//  private Long processInstanceId;
//
//  @Column(name = "payload", columnDefinition = "TEXT")
//  private String payload;
//
//  @Column(name = "created_at")
//  @Builder.Default
//  private LocalDateTime createdAt = LocalDateTime.now();
// }

@Entity
@Table(name = "soar_processes")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SoarProcess {
  @jakarta.persistence.Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "case_id")
  private String caseId;

  @Column(name = "variables", columnDefinition = "TEXT")
  private String variables;

  @Column(name = "process_instance_key")
  private String processInstanceKey;

  @Column(name = "process_definition_id")
  private String processDefinitionId;

  @Column(name = "created_at")
  @Builder.Default
  private LocalDateTime createdAt = LocalDateTime.now();
}
