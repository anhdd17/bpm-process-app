package com.sonet.bpm.repository;

import com.sonet.bpm.model.IssueProcessInstance;
import java.util.*;
// import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

//
// @Repository
// public interface IssueProcessInstanceRepository
//    extends MongoRepository<IssueProcessInstance, String> {
//  Optional<IssueProcessInstance> findByIssueKey(String issueKey);
// }
@Repository
public interface IssueProcessInstanceRepository extends JpaRepository<IssueProcessInstance, Long> {
  Optional<IssueProcessInstance> findByIssueKey(String issueKey);

  // using custom query by @modyfiying in jpa
  @Modifying
  @Transactional
  @Query("UPDATE IssueProcessInstance i SET i.issueStatus = :status WHERE i.issueKey = :issueKey")
  int updateIssueStatusByIssueKey(
      @Param("issueKey") String issueKey, @Param("status") String status);

  @Transactional
  @Modifying
  @Query("DELETE FROM IssueProcessInstance i WHERE i.issueKey = :issueKey")
  int deleteAllByIssueKey(String issueKey);
}
