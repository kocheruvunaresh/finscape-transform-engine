package com.finscape.xmltransformer.audit.service;

import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finscape.xmltransformer.audit.model.ServiceLog;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.repository.AuditRepository;

@Service
public class AuditServiceImpl implements AuditService
{

    private static final Logger logger = LoggerFactory.getLogger( AuditServiceImpl.class );
    
    @Autowired
    private AuditRepository auditRepository;
    
    @Override
    public void saveAudit( AuditTrail audit )
    {
        auditRepository.save( audit );
        createServiceLog( audit );
    }
    
    private void createServiceLog( AuditTrail audit )
    {
        try
        {
            ServiceLog serviceLog= ServiceLog.builder()
                    .apiId( audit.getApiId() )
                    .apiRegion( audit.getApiRegion() )
                    .apiTime( audit.getApiTime() == null ? 0 : audit.getApiTime() )
                    .backendResponseCode( audit.getBackendResponseCode() )
                    .ipAddress( audit.getIpAddress() )
                    .method( audit.getMethod() )
                    .operationId( audit.getOperationID() )
                    .operationName( audit.getOperationName() )
                    .requestSize( audit.getRequestSize() )
                    .requestTimestamp( new Date() )
                    .responseCode( audit.getResponseCode() )
                    .responseSize( audit.getResponseSize() == null ? 0 : audit.getResponseSize() )
                    .serviceId( audit.getServiceID() )
                   // .serviceLogId( audit.getAuditTrailId() )
                    .serviceName( (audit.getServiceName()==null ? "" : audit.getServiceName()) )
                    .serviceTime( (audit.getServiceTime()==null ? 0 : audit.getServiceTime()) )
                    .serviceType( audit.getServiceType() )
                    .status( audit.getStatus() )
                    .subscriptionId( audit.getSubscriptionKey() )
                    .url( audit.getUrl() )
                    .userId( audit.getUserId() )
                    .build();   
            
            logger.info( serviceLog.toString() );
        }
        catch ( Exception e )
        {
            logger.error( "Failed to create service log for audit. Reason - {}", e );
            e.printStackTrace();
        }
        
    }

}
