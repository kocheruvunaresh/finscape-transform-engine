package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.EmailAdapterHistoryEntity;

@Repository
public interface EmailAdapterHistoryEntityRepository extends JpaRepository<EmailAdapterHistoryEntity,Long>{

}
