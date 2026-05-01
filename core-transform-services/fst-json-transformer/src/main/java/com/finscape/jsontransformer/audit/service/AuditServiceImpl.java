package com.finscape.jsontransformer.audit.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finscape.jsontransformer.audit.model.ServiceLog;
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
        createServiceLog( audit );
        auditRepository.save( audit );
    }
    
    private void createServiceLog( AuditTrail audit )
    {
        ServiceLog serviceLog= ServiceLog.builder()
                .apiId( audit.getApiId() )
                //.apiRegion( audit.getApiRegion() )
                .apiTime( audit.getApiTime() )
                .backendResponseCode( audit.getBackendResponseCode() )
                //.ipAddress( audit.getIpAddress() )
                .method( audit.getMethod() )
                .operationId( audit.getOperationID() )
                .operationName( audit.getOperationName() )
               // .requestSize( audit.getRequestSize() )
               // .requestTimestamp( new Date() )
                .responseCode( audit.getResponseCode() )
                //.responseSize( audit.getResponseSize() )
                .serviceId( audit.getServiceID() )
                //.serviceLogId( audit.getAuditTrailId() )
                .serviceName( (audit.getServiceName()==null? "" : audit.getServiceName())   )
                //.serviceTime( (audit.getServiceTime()==null?0: audit.getServiceTime()))
                .serviceType( audit.getServiceType() )
                .status( audit.getStatus() )
                //.subscriptionId( audit.getSubscriptionKey() )
                .url( audit.getUrl() )
                //.userId( audit.getUserId() )
                .build();   
        
        logger.info( serviceLog.toString() );
        
    }

}
