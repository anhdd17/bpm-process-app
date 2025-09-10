package com.sonet.bpm.repository;

import com.sonet.bpm.model.SoarProcess;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// @Repository
// public interface SoarProcessRepository extends MongoRepository<SoarProcess, String> {
//  List<SoarProcess> findByCaseIdOrderByCreatedAtAsc(String caseId);
// }

@Repository
public interface SoarProcessRepository extends JpaRepository<SoarProcess, String> {
  List<SoarProcess> findByCaseIdOrderByCreatedAtAsc(String caseId);
}
