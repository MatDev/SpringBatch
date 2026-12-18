package com.xanxs.engine_core_job.domain.repository;


import com.xanxs.engine_core_job.domain.entity.CoreError;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CoreErrorRepository extends JpaRepository<CoreError, Long> {

    List<CoreError> findAllByExecutionIdOrderByLineNumberAsc(String executionId);

    @Query("select count(error) from CoreError error where error.execution.id = :executionId")
    long countForExecution(@Param("executionId") String executionId);
}
