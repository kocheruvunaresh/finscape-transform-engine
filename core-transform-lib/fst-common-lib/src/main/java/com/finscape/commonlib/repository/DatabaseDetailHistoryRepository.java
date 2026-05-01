package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.DatabaseDetailsHistory;

@Repository
public interface DatabaseDetailHistoryRepository extends JpaRepository<DatabaseDetailsHistory, Long>{ 

}
