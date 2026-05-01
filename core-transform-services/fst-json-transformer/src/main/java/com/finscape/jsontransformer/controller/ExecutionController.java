package com.finscape.jsontransformer.controller;

import java.util.Optional;

import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.google.gson.JsonObject;
import com.finscape.jsontransformer.service.APIManagerService;
import com.finscape.jsontransformer.service.DestinationService;
import com.finscape.jsontransformer.util.CommonUtil;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;

@RestController
@CrossOrigin
public class ExecutionController
{
    private static final Logger logger = LoggerFactory.getLogger( ExecutionController.class );

    @Autowired
	APIManagerService genericService;
    
    @Autowired
    DestinationService destinationService;
    
	@Autowired
	private CommonUtil commonUtil;

//    @PostMapping( "/execute/service" )
    public ResponseEntity<String> validate(@RequestBody Optional<String> payloadStr)
    {
    	ResponseEntity<String> returnObj = null;
    	String payloadTransaction = "";
		if (payloadStr.isPresent()) {
			payloadTransaction = payloadStr.get();
		}
		
		JSONParser parser = new JSONParser();
		JSONObject json;
		try {
			json = (JSONObject) parser.parse(payloadTransaction);
			String version="1.1";
			//JSONObject payload= (JSONObject)json.get("bodydetails");
            JsonObject payload= commonUtil.convertPayloadAsJSONObject(json.get("bodydetails").toString());

			JSONObject payloadHeaders = (JSONObject)json.get("header");
			if(payloadHeaders.get("version").toString() !=null) {
				version=payloadHeaders.get("version").toString();
			}
			
			String serviceName = payloadHeaders.get("serviceName").toString();
            String operationName = payloadHeaders.get("operationName").toString();
			
			ServiceDefinitionDTO definition  = genericService.prepareDataObject( serviceName, operationName, Double.valueOf(version), null);
            if ( definition == null )
            {
				return new ResponseEntity<String>("{\"status\": \"failure\", \"message\": \"Invalid Service Name or Operation Name\"}", new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
			}
			
			returnObj = destinationService.execute(payload, definition, null, null, null);
			JSONObject resObj = new JSONObject();
			resObj.put("apiResponseBody", returnObj.getBody());
			resObj.put("apiResponseStatusCode", returnObj.getStatusCode());
			HttpHeaders headers = new HttpHeaders();
			headers.set("Content-Type", "application/json");
			return new ResponseEntity<String>( resObj.toString(), headers, HttpStatus.OK);
//			return returnObj;
		}  catch (Exception e) {
			logger.error(e.getMessage()); 
			return new ResponseEntity<String>( "{\"status\": \"failure\", \"message\":" + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
    	
    }
}
