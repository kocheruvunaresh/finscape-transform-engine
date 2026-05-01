package com.finscape.commonlib.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.finscape.commonlib.model.BillerReceiptEntity;

@Transactional
@Repository
public interface BillerReceiptRepository
		extends JpaRepository<BillerReceiptEntity, Long>, JpaSpecificationExecutor<BillerReceiptEntity> {

	public static final String GET_PENDING_RECEIPT_DETAILS = "SELECT biller.id, biller.billerName, biller.billerMoreDetails, "
			+ "biller.notificationOperationId, sd.id, sd.serviceType, sd.name, sd.version, op.appOperationName,  "
			+ " biller.notificationType, biller.sendNotificationsCronExpn, billerReceipt.receiptDetails, billerReceipt.receiptId, billerReceipt.retryCount "
			+ " FROM ServiceDefinition sd " 
			+ " INNER JOIN Operation op ON sd.id = op.servicedefinition_serviceid "
			+ " INNER JOIN BillerMaintenanceEntity biller ON biller.notificationOperationId = op.id and sd.id = biller.notificationServiceId "
			+ " INNER JOIN BillerReceiptEntity billerReceipt ON billerReceipt.billerName = biller.billerName "
			+ " WHERE billerReceipt.notificationStts in ('FAIL','INITIATED') and billerReceipt.retryCount < :retryCount ";

	@Query(value = GET_PENDING_RECEIPT_DETAILS)
	public List<Object[]> getPendingReceiptDetails(@Param("retryCount") int retryCount);

	@Transactional
	@Modifying
	@Query(value = "update BillerReceiptEntity c set c.notificationStts = :notificationStts, "
			+ " c.destinationRequest = :destinationRequest, c.retryCount = c.retryCount+1, "
			+ " c.destinationResponse = :destinationResponse where c.receiptId= :receiptId")
	int updateNotificationStatus(@Param("notificationStts") String notificationStts, @Param("receiptId") int receiptId,
			@Param("destinationRequest") String destinationRequest,
			@Param("destinationResponse") String destinationResponse);

	public BillerReceiptEntity findByAcEntrySrNo(String acEntrySrNo);

	public BillerReceiptEntity findByAcEntrySrNoAndBillerName(String acEntrySrNo, String billerName);

	@Query(value = "SELECT * FROM biller_receipt_dtls WHERE  biller_name LIKE :billerName and (notification_date >= :startDate AND notification_date <= :endDate)", nativeQuery = true)
	List<BillerReceiptEntity> getBillerReportDetails(@Param("billerName") String billerName,
			@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

	@Query(value = "SELECT * FROM biller_receipt_dtls WHERE notification_date >= :startDate AND notification_date <= :endDate", nativeQuery = true)
	List<BillerReceiptEntity> getBillerReportDetailsDt(@Param("startDate") LocalDateTime startDate,
			@Param("endDate") LocalDateTime endDate);

	@Query(value = "SELECT distinct biller_name from  biller_receipt_dtls", nativeQuery = true)
	public List<Object> getAllBillerDetails();
	
	@Transactional
	@Modifying
	@Query(value = "update BillerReceiptEntity c set c.notificationStts = :notificationStts, "
			+ " c.destinationRequest = :destinationRequest, c.retryCount = c.retryCount+1, notificationUrl = :notificationUrl, "
			+ " c.destinationResponse = :destinationResponse where c.receiptId= :receiptId")
	int updateNotificationStatus(@Param("notificationStts") String notificationStts, @Param("receiptId") int receiptId,
			@Param("destinationRequest") String destinationRequest,
			@Param("destinationResponse") String destinationResponse, @Param("notificationUrl") String notificationUrl);

}
