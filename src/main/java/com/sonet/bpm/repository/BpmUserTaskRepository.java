package com.sonet.bpm.repository;

import com.sonet.bpm.common.enums.UserTaskStatus;
import com.sonet.bpm.model.BpmUserTask;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface BpmUserTaskRepository extends JpaRepository<BpmUserTask, Long> {
  @Query(
      "SELECT b.processInstanceKey FROM BpmUserTask b WHERE b.targetTaskId = :targetTaskId ORDER BY b.id DESC LIMIT 1")
  Optional<String> findProcessInstanceKeyByTargetTaskId(@Param("targetTaskId") String targetTaskId);

  Optional<BpmUserTask> findFirstByTargetTaskIdAndStatus(
      String targetTaskId, UserTaskStatus status);

  Optional<BpmUserTask> findByTargetTaskIdAndStatus(String targetTaskId, UserTaskStatus status);

  List<BpmUserTask> findAllByTaskKeyFilter(String taskKeyFilter);
}
