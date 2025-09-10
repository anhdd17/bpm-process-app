package com.sonet.bpm.repository;

import com.sonet.bpm.model.PendingUserTaskRetry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface RetryTaskRepository extends JpaRepository<PendingUserTaskRetry, Long> {

  List<PendingUserTaskRetry> findByRetryStatusNot(String retryStatus);

  // lấy cả bản ghi chưa có retryStatus (null) và không phải SUCCESS và FAILED:
  @Query(
      "SELECT p FROM PendingUserTaskRetry p "
          + "WHERE p.retryStatus IS NULL OR (p.retryStatus <> 'SUCCESS' AND p.retryStatus <> 'FAILED')")
  List<PendingUserTaskRetry> findPendingTasks();

  boolean existsByProcessInstanceIdAndUserTaskKeyAndSourceType(
      String processInstanceId, String userTaskKey, String sourceType);
}
