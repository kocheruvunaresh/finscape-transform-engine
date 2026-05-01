package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.ServiceChannelHistory;

@Repository
@Transactional
public interface ServiceChannelHistoryRepository extends JpaRepository<ServiceChannelHistory, String> {

}
