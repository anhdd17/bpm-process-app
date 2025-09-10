package com.sonet.bpm.repository;

import com.sonet.bpm.model.SignetTask;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SignetTaskRepository extends JpaRepository<SignetTask, Long> {
  Optional<SignetTask> findBySignetTaskId(String signetTaskId);
}
