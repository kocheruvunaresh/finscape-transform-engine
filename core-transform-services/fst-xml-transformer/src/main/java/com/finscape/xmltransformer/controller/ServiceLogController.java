package com.finscape.xmltransformer.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.finscape.xmltransformer.audit.model.ServiceLog;
import com.finscape.xmltransformer.audit.repository.ServiceLogRepository;

import java.util.Date;

//@RestController
@RequestMapping("/apimanager/servicereport")
//@Slf4j
public class ServiceLogController {

    Logger logger = LoggerFactory.getLogger(ServiceLogController.class);

    @Autowired
    ServiceLogRepository serviceLogRepository;

    @GetMapping("/byTime")
    public ServiceLog getServiceReportDetails()
    {
        //return serviceLogRepository.findAll();

        ServiceLog serviceLog= ServiceLog.builder().serviceName("Customer Service")
                .operationName("Fetch Customer Details")
                .serviceType("Json2SOAP")
                .apiId("2132134")
                .method("GET")
                .ipAddress("172.10.24.19")
                .apiTime(100)
                .subscriptionId("MTN")
                .userId("MTN")
                .url("https://12.34.343.25/Customer/")
                .status("Success")
                .responseCode(200)
                .backendResponseCode(200)
                .apiRegion("APAC")
                .requestTimestamp1(new Date())
                .build();
        serviceLogRepository.save(serviceLog);
       // logger.info(serviceLog.toString());
        String tempLog="{ServiceLog:test"+",operationName:"+serviceLog.getOperationName()+",serviceType:"+serviceLog.getServiceType()+",apiId:"+serviceLog.getApiId()+",method:"+serviceLog.getMethod()+",ipAddress:"+serviceLog.getIpAddress()+",apiTime:"+serviceLog.getApiTime()+",subscriptionId:"+serviceLog.getSubscriptionId()+",userId:"+serviceLog.getUserId()+",url:"+serviceLog.getUrl()+",status:"+serviceLog.getStatus()+",responseCode:"+serviceLog.getResponseCode()+",backendResponseCode:"+serviceLog.getBackendResponseCode()+",requestTimestamp1:"+serviceLog.getRequestTimestamp1()+"}";
        logger.info(tempLog);
        logger.info(serviceLog.toString());

        return serviceLog;
    }
}
