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

import com.finscape.commonlib.model.BillerMaintenanceEntity;

@Transactional
@Repository
public interface BillerMaintenanceRepository extends JpaRepository<BillerMaintenanceEntity, Long>,
		JpaSpecificationExecutor<BillerMaintenanceEntity> {

	public static final String GET_BILLER_DETAILS = "SELECT biller.id, biller.billerName, biller.billerDesc, "
			+ " biller.billerMoreDetails, biller.validationOperationId, "
			+ " sd.id, sd.serviceType, sd.name, sd.version, op.appOperationName " + " FROM ServiceDefinition sd "
			+ " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " INNER JOIN BillerMaintenanceEntity biller ON biller.validationOperationId = op.id "
			+ " WHERE biller.billerName = :billerName and biller.transferType = :transferType and biller.activeStatus='Y'";

	@Query(value = GET_BILLER_DETAILS)
	public List<Object[]> retrieveBillerDetails(@Param("billerName") String billerName,
			@Param("transferType") String transferType);

	public BillerMaintenanceEntity findByIdAndVersionNo(Long id, Long versionNo);

	public void deleteByIdAndVersionNoAndAuthorizedStatus(Long id, int versionNo, String rejectStatus);

	public BillerMaintenanceEntity findByIdAndAuthorizedStatus(Long id, String authStatus);

	@Query(value = "SELECT max(biller_id) FROM biller_dtls", nativeQuery = true)
	public Long getNextId();

	public void deleteByIdAndVersionNo(Long id, int versionNo);

	public BillerMaintenanceEntity findByIdAndVersionNo(Long id, int versionNo);

	public List<BillerMaintenanceEntity> fetchListById(Long id);

	public BillerMaintenanceEntity findByBillerName(String billerName);

	@Query(value = "select bme.id, bme.billerName, bme.billerDesc, bme.billerMoreDetails, bme.validationServiceId, bme.validationOperationId,"
			+ " bme.notificationServiceId, bme.notificationOperationId, bme.notificationRequiredFlag, bme.flexcubeDbViewName, bme.notificationType,"
			+ " bme.fileTypeFormat, bme.createdBy, bme.createdDate, bme.modifiedBy, bme.updatedDate, bme.downloadReceiptsServiceId, "
			+ " bme.downloadReceiptsOperationId, bme.transferType, bme.authorizedBy, bme.authorizedDate, bme.authorizedStatus, bme.versionNo, bme.enableNotifications, "
			+ " cu.userName as createdByName, mu.userName as modifiedByName, au.userName as authorizedByName from BillerMaintenanceEntity bme "
			+ " left join LoginUserEntity cu on bme.createdBy = cu.id "
			+ " left join LoginUserEntity mu on bme.modifiedBy = mu.id "
			+ " left join LoginUserEntity au on bme.authorizedBy = au.id order by bme.id asc ")
	public List<Object[]> getAllBillerData();

	public static final String GET_SERVICE_DETAILS = "SELECT sd.id, op.id " + " FROM ServiceDefinition sd "
			+ " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " WHERE sd.name = :serviceName AND op.appOperationName = :operationName AND sd.version = :version ";

	@Cacheable(value = "service_biller_details", key = " #root.methodName + #serviceName + #operationName + #version", unless = "#serviceName==null or #serviceName.length()==0 or #operationName==null or #operationName.length()==0 or #version==null")
	@Query(value = GET_SERVICE_DETAILS)
	public List<Object[]> retrieveBillerServiceDetails(@Param("serviceName") String serviceName,
			@Param("operationName") String operationName, @Param("version") double version);

	public static final String GET_POSTPAYMENT_BILLER_DETAILS = "SELECT biller.id, biller.billerName, biller.billerDesc, "
			+ " biller.billerMoreDetails, sd.serviceType, sd.name, sd.version, op.appOperationName, "
			+ " biller.notificationRequiredFlag, biller.flexcubeDbViewName,"
			+ " biller.notificationType, biller.fileTypeFormat, biller.downloadRecptCronExpn "
			+ " FROM ServiceDefinition sd " + " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " INNER JOIN BillerMaintenanceEntity biller ON biller.downloadReceiptsOperationId = op.id and sd.id = biller.downloadReceiptsServiceId  "
			+ " WHERE biller.enableNotifications='Y' and biller.authorizedStatus='A' and biller.notificationRequiredFlag = 'Y' ";

	@Query(value = GET_POSTPAYMENT_BILLER_DETAILS)
	public List<Object[]> getPostPaymentBillerDetails(@Param("notificationFlag") String notificationFlag);

	@Modifying
	@Query("UPDATE BillerMaintenanceEntity b SET b.activeStatus = :activeStatus WHERE b.id = :id and b.versionNo = :versionNo and b.authorizedStatus = :authorizedStatus")
	int modifyActiveStatus(@Param("id") Long id, @Param("versionNo") Integer versionNo,
			@Param("authorizedStatus") String authorizedStatus, @Param("activeStatus") String activeStatus);

	public BillerMaintenanceEntity findByIdAndVersionNoAndAuthorizedStatus(Long id, Integer versionNo,
			String authStatus);

}