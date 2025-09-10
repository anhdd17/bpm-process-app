package com.sonet.bpm.service;

import com.sonet.bpm.common.enums.UserTaskStatus;
import com.sonet.bpm.model.BpmUserTask;
import com.sonet.bpm.repository.BpmUserTaskRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BpmUserTaskService {
  private final BpmUserTaskRepository repository;

  public Long savingBpmUserTask(BpmUserTask task) {
    BpmUserTask savedTask = repository.save(task);
    return savedTask.getAutoId();
  }

  @Transactional
  public BpmUserTask completeUserTask(Long taskId) {
    BpmUserTask task =
        repository
            .findById(taskId)
            .orElseThrow(
                () -> new EntityNotFoundException("Không tìm thấy task với ID: " + taskId));
    if (task.getStatus() == UserTaskStatus.COMPLETED) {
      return task;
    }
    task.setStatus(UserTaskStatus.COMPLETED);
    task.setCompletedAt(LocalDateTime.now());
    return repository.save(task);
  }

  public Optional<String> getProcessInstanceKeyByTargetTaskId(String targetTaskId) {
    log.info("Finding processInstanceKey for targetTaskId: {}", targetTaskId);
    return repository.findProcessInstanceKeyByTargetTaskId(targetTaskId);
  }

  // Trong BpmUserTaskService.java

  public Optional<BpmUserTask> findCreatedTaskByTargetId(String targetTaskId) {
    log.info("Finding CREATED task with targetTaskId: {}", targetTaskId);
    return repository.findFirstByTargetTaskIdAndStatus(targetTaskId, UserTaskStatus.CREATED);
  }

  public Optional<BpmUserTask> findTaskByTargetTaskIdAndStatus(String targetTaskId) {
    log.info("Finding CREATED task with targetTaskIdAndStatus: {}", targetTaskId);
    return repository.findByTargetTaskIdAndStatus(targetTaskId, UserTaskStatus.CREATED);
  }

  //    findByTaskKeyFilter
  public List<BpmUserTask> findByUserTaskKeyFilter(String taskKeyFilter) {
    log.info("Finding CREATED task with findByUserTaskKeyFilter: {}", taskKeyFilter);
    return repository.findAllByTaskKeyFilter(taskKeyFilter);
  }
}
