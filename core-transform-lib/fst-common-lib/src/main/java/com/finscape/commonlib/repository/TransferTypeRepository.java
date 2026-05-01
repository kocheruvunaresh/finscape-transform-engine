package com.finscape.commonlib.repository;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.finscape.commonlib.model.TransferTypeEntity;

@Transactional
@Repository
public interface TransferTypeRepository
		extends JpaRepository<TransferTypeEntity, Long>, JpaSpecificationExecutor<TransferTypeEntity> {

	List<TransferTypeEntity> findById(int id);

	void deleteById(int id);

	void deleteByIdAndVersionNoAndAuthorizedStatus(int id, int versionNo, String authStatus);

	TransferTypeEntity findByIdAndVersionNo(int id, int versionNo);

	TransferTypeEntity findByIdAndAuthorizedStatus(int id, String authStatus);

	@Query(value = "SELECT max(payment_id) FROM TRANSFER_TYPE", nativeQuery = true)
	public Integer getNextId();

	public void deleteByIdAndVersionNo(int id, int versionNo);

	public TransferTypeEntity findByTransactionType(String transactionType);

	@Query(value = "select tte.id, tte.transactionType, tte.transactionTypeDesc, tte.additionalFields, tte.apiOperationId, tte.apiServiceId, "
			+ " tte.prefix, tte.prefix2, tte.prefixFlagRequired, tte.prefixValue, tte.uri, tte.uri2, tte.createdBy, tte.createdDate, "
			+ " tte.modifiedBy, tte.updatedDate, tte.versionNo, tte.cdataFlag, tte.authorizedBy, tte.authorizedDate, tte.authorizedStatus, "
			+ "	cu.userName as createdByName, mu.userName as modifiedByName, au.userName as authorizedByName from TransferTypeEntity  tte "
			+ " left join LoginUserEntity cu on tte.createdBy = cu.id left join LoginUserEntity mu on tte.modifiedBy = mu.id "
			+ " left join LoginUserEntity au on tte.authorizedBy = au.id order by tte.id asc ")
	List<Object[]> getAllPaymentData();
	
	public static final String GET_TRANSFERTYPE_DETAILS = "SELECT biller.id, biller.transactionType, biller.transactionTypeDesc, "
			+ " biller.uri, biller.prefix, biller.uri2, biller.prefix2, biller.prefixFlagRequired, biller.prefixValue, "  
			+ "	biller.additionalFields, sd.serviceType, sd.name, sd.version, op.appOperationName, biller.cdataFlag"
			+ " FROM ServiceDefinition sd "
			+ " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " INNER JOIN TransferTypeEntity biller ON biller.apiOperationId = op.id and biller.apiServiceId = sd.id"
			+ " WHERE biller.authorizedStatus='A' and biller.transactionType = :transactionType and biller.activeStatus='Y' ";

	@Cacheable(value = "transfertype_details", key = " #root.methodName + #transactionType", unless = "#transactionType==null or #transactionType.length()==0")
	@Query(value = GET_TRANSFERTYPE_DETAILS)
	public List<Object[]> retrieveTransferTypeDetails(@Param("transactionType") String transactionType);

	@Modifying
	@Query("UPDATE TransferTypeEntity b SET b.activeStatus = :activeStatus WHERE b.id = :id and b.versionNo = :versionNo and b.authorizedStatus = :authorizedStatus")
	int modifyActiveStatus(@Param("id") int id, @Param("versionNo") Integer versionNo, @Param("authorizedStatus") String authorizedStatus, @Param("activeStatus") String activeStatus);

	public TransferTypeEntity findByIdAndVersionNoAndAuthorizedStatus(int id, Integer versionNo, String authStatus);


}
