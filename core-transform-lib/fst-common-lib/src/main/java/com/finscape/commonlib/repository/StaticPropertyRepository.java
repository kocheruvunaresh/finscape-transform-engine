package com.finscape.commonlib.repository;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.StaticPropertyEntity;

@Transactional
@Repository
public interface StaticPropertyRepository
		extends JpaRepository<StaticPropertyEntity, Long>, JpaSpecificationExecutor<StaticPropertyEntity> {

	public List<StaticPropertyEntity> findById(int id);

	public void deleteById(int id);

	public StaticPropertyEntity findByIdAndVersionNo(int id, int versionNo);

	public StaticPropertyEntity findByIdAndAuthorizedStatus(int id, String authStatus);

	public void deleteByIdAndVersionNoAndAuthorizedStatus(int id, int versionNo, String authStatus);

	@Query(value = "select ui from StaticPropertyEntity ui where id = :id")
	public List<StaticPropertyEntity> fetchListById(int id);

	@Query(value = "SELECT max(id) FROM STATIC_PRPTY", nativeQuery = true)
	public Integer getNextId();

	public StaticPropertyEntity findByPrptyName(String prptyName);

	public void deleteByIdAndVersionNo(int id, int versionNo);

	@Query(value = "SELECT sp.id, sp.prptyName, sp.prptyValue, sp.createdDate, sp.createdBy, sp.updatedDate, sp.modifiedBy, sp.versionNo, "
			+ " sp.authorizedBy, sp.authorizedDate, sp.authorizedStatus, cu.userName AS createdByName,mu.userName AS modifiedByName, "
			+ " au.userName AS authorizedByName FROM StaticPropertyEntity sp "
			+ " LEFT JOIN LoginUserEntity cu ON sp.createdBy = cu.id "
			+ " LEFT JOIN LoginUserEntity mu ON sp.modifiedBy = mu.id LEFT JOIN LoginUserEntity au ON sp.authorizedBy = au.id ORDER BY sp.id ASC")
	public List<Object[]> getAllStaticPropData();
	
	// below method is using in jsontoxml
	public static final String GET_ALL_PROPERTIES = "SELECT aa.prptyName, aa.prptyValue from StaticPropertyEntity aa where aa.authorizedStatus = 'A' ";

	@Cacheable(value = "fetchPropertyDetails", key = " #root.methodName", unless = "")
	@Query(value = GET_ALL_PROPERTIES)
	public List<Object[]> fetchPropertyDetails();
	
}
