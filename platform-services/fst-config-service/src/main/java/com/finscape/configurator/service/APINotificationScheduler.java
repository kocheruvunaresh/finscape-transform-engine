package com.finscape.configurator.service;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.finscape.commonlib.dto.APIAlertDTO;
import com.finscape.commonlib.dto.OperationListDTO;
import com.finscape.commonlib.dto.ServiceDefinitionListDTO;
import com.finscape.commonlib.model.APINotificationMailEntity;
import com.finscape.commonlib.repository.APINotificationMailRepository;

import lombok.extern.log4j.Log4j2;


@Component
@Log4j2
public class APINotificationScheduler {
	
	static Logger logger = LoggerFactory.getLogger(APINotificationScheduler.class);
	
	@Autowired
	ServiceDefinitionService service;
	
	@Autowired
	@Qualifier("apiAlertMailSender")
	public MailSender mailSender;

	@Value( "${apiNotifiction.apiAlertRequired}" )
    private boolean apiAlertRequired;
	
	@Autowired
	APINotificationMailRepository apiNotificationMailRepository;

	@Scheduled(cron = "${apiNotifiction.apiAlert}")
	public void sendNotificationAlert() {
		
		log.info( "apiAlertRequired == "+apiAlertRequired);
		if(apiAlertRequired) {
			
			Optional<APINotificationMailEntity> mailIdProp = apiNotificationMailRepository.findById(1);
			APINotificationMailEntity apiNotificationMailEntity=null;
			if (mailIdProp.isPresent()) {
				apiNotificationMailEntity = mailIdProp.get();
				logger.info("getToMailId == " + apiNotificationMailEntity.getToMailId());
				
				List<ServiceDefinitionListDTO> list = service.getAllServices();
				List<APIAlertDTO> apiDetailsList = new ArrayList<>();
				
				for (ServiceDefinitionListDTO serviceDefinition : list) {

					for (OperationListDTO operation : serviceDefinition.getOperations()) {
						APIAlertDTO apiAlertDTO = new APIAlertDTO();
						apiAlertDTO.setServiceName(serviceDefinition.getName());
						apiAlertDTO.setVersion("" + serviceDefinition.getVersion());
						apiAlertDTO.setOperationName(operation.getAppOperationName());
						apiAlertDTO.setUrl(operation.getServerURL());
						logger.info("getServiceName == " + apiAlertDTO.getServiceName()+", getOperationName== "+apiAlertDTO.getOperationName()+", getServerURL == "+apiAlertDTO.getUrl() );
						int respCode=testAPI(operation.getServerURL());
						System.out.println("respCode == " + respCode);
						if(respCode == 404) {
							apiDetailsList.add(apiAlertDTO);
						}

					}
				}
				
				mailSender.sendMail(apiNotificationMailEntity, apiDetailsList);
				
			}
			
		} else {
			log.info("apiAlertRequired == "+apiAlertRequired);
		}
	}
	
	private int testAPI(String serviceURL) {
		
		int responseCode = 404;
		URL url;
		try {
			url = new URL(serviceURL);
			
			HttpURLConnection.setFollowRedirects(false);
			HttpURLConnection connection = (HttpURLConnection) url.openConnection();
			connection.setRequestMethod("PUT");

			responseCode = connection.getResponseCode();

		} catch (MalformedURLException e) {
			log.info("MalformedURLException == "+e.getMessage());
			responseCode = 404;
		} catch (IOException e) {
			log.info("IOException == "+e.getMessage());
			responseCode = 404;
		}
		return responseCode;
	}

}