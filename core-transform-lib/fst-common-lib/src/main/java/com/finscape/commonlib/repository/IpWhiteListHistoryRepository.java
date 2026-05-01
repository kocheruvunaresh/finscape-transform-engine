package com.finscape.commonlib.repository;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.IPWhitelistHistoryEntity;

@Repository
@Transactional
//@ComponentScan
public interface IpWhiteListHistoryRepository extends JpaRepository<IPWhitelistHistoryEntity, Long> {

	void deleteByIdAndVersionNoAndAuthorizedStatus(int id, int versionNo, String rejectStatus);
}
