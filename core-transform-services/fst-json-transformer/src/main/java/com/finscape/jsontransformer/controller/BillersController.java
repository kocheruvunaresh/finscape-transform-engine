package com.finscape.jsontransformer.controller;

import java.util.Date;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import jakarta.servlet.http.HttpServletRequest;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.finscape.jsontransformer.audit.service.AuditService;
import com.finscape.jsontransformer.audit.utils.AuditUtils;
import com.finscape.jsontransformer.service.BillersService;
import com.finscape.jsontransformer.util.CommonUtil;
import com.finscape.commonlib.dto.BillerMaintenanceDTO;
import com.finscape.commonlib.dto.TransferTypeDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.ServiceType;
import io.swagger.v3.oas.annotations.Operation;

/**
 * @author Naresh
 */
@RestController
@CrossOrigin
public class BillersController
{
	private static Logger logger = LoggerFactory.getLogger(BillersController.class);

	@Autowired
	private AuditUtils auditUtils;

	@Autowired
	private AuditService auditService;

	@Autowired
	private BillersService genericService;
	
	@Autowired
	private CommonUtil commonUtil;

	@PostMapping("/cbzesb/api/1.1")
	@Operation
	public ResponseEntity<Object> billerValidation(@RequestBody Optional<String> payload, HttpServletRequest request)
			throws Exception {
		ResponseEntity<Object> responseEntity = null;

		Long apiStartTime = System.nanoTime();

		AuditTrail audit = new AuditTrail();
		auditUtils.extractDataFromHeaders(request, audit);
		HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", "text/xml");
		String formatType = "";

        try
        {
			String payloadTransaction = "";
            if ( payload.isPresent() )
            {
				payloadTransaction = payload.get();
				try {
					JsonObject json = new Gson().fromJson(payloadTransaction, JsonObject.class);
					formatType = "json";
				} catch (Exception e) {
					formatType = "xml";
				}
			}	
			JsonObject json = commonUtil.convertPayloadAsJSONObject(payloadTransaction);
			String temRequestXml 	=   json.get("soapenvEnvelope").getAsJsonObject().get("soapenvBody").getAsJsonObject().get("temSubmitTransaction").getAsJsonObject().get("temRequestXml").getAsString().trim();
			String auditReference 	= 	json.get("soapenvEnvelope").getAsJsonObject().get("soapenvBody").getAsJsonObject().get("temSubmitTransaction").getAsJsonObject().get("temReference").getAsString().trim();
			String userName 		= 	json.get("soapenvEnvelope").getAsJsonObject().get("soapenvBody").getAsJsonObject().get("temSubmitTransaction").getAsJsonObject().get("temUsername").getAsString().trim();
			String password 		= 	json.get("soapenvEnvelope").getAsJsonObject().get("soapenvBody").getAsJsonObject().get("temSubmitTransaction").getAsJsonObject().get("temPassword").getAsString().trim();
			String transactionType 	= 	json.get("soapenvEnvelope").getAsJsonObject().get("soapenvBody").getAsJsonObject().get("temSubmitTransaction").getAsJsonObject().get("temTransactionType").getAsString().trim();
			String aSystem 			= 	json.get("soapenvEnvelope").getAsJsonObject().get("soapenvBody").getAsJsonObject().get("temSubmitTransaction").getAsJsonObject().get("temaSystem").getAsString().trim();
			audit.setChannelType(aSystem);
			audit.setUserId(userName);
			audit.setAuditRefNo( auditReference);
			
			JsonObject temRequestXmljson = commonUtil.convertPayloadAsJSONObject(temRequestXml);
			String FIELD_NAME		= 	"";
			String FIELD_VALUE 		= 	"";
			JSONObject mainRequest = new JSONObject();
			if (temRequestXmljson.get("BILL_VALIDATION") != null && temRequestXmljson.get("BILL_VALIDATION").toString().length() > 0) {
				FIELD_NAME = temRequestXmljson.get("BILL_VALIDATION").getAsJsonObject().get("FIELD_NAME").getAsString();
				FIELD_VALUE = temRequestXmljson.get("BILL_VALIDATION").getAsJsonObject().get("FIELD_VALUE").getAsString();

				mainRequest.put("memberNumber", FIELD_VALUE);
				mainRequest.put("fieldValue", FIELD_VALUE);
				mainRequest.put("FIELD_VALUE", FIELD_VALUE);
				mainRequest.put("FIELD_NAME", FIELD_NAME);
				mainRequest.put("fieldName", FIELD_NAME);
				mainRequest.put("universityName", FIELD_NAME);
				mainRequest.put("auditRefNo", auditReference);
				mainRequest.put("userName", userName);
				System.out.println("mainRequest == " + mainRequest);
			}
			
			logger.info("userName == "+userName+", password == "+password+", transactionType == "+transactionType);

			audit.setSourceRequest(commonUtil.maskData(payloadTransaction));
			audit.setSourceRequestDate(new Date());
			audit.setServiceType(ServiceType.JSON2JSON.toString());
			genericService.retrieveBillerServiceDetails("cbzesb", "api", 1.1 , audit);
			audit.setApiId(transactionType);
			BillerMaintenanceDTO billerDTO = genericService.prepareBillersDataObject(FIELD_VALUE, FIELD_NAME, transactionType);

			if (billerDTO != null && billerDTO.getId() > 0) {

				boolean credStatus = genericService.validateUserCredentials(userName, password);
				if (!credStatus) {
					StringBuilder mainResp = new StringBuilder();
					mainResp = new StringBuilder();
					mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
					mainResp.append("<soap:Body>");
					mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
					mainResp.append("<SubmitTransactionResult><![CDATA[<BILL_VALIDATION>");
					mainResp.append("<STATUS>");
					mainResp.append("<VALID>N</VALID>");
					mainResp.append("<DESC>Invalid Credentials</DESC>");
					mainResp.append("</STATUS>");
					mainResp.append("</BILL_VALIDATION>]]></SubmitTransactionResult>");
					mainResp.append("</SubmitTransactionResponse>");
					mainResp.append("</soap:Body>");
					mainResp.append("</soap:Envelope>");
					return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.INTERNAL_SERVER_ERROR);
				}

				genericService.getAdditionalParams(billerDTO.getBillerMoreDetails(), "additional_params_validation", mainRequest);
				genericService.fieldMappingBillers(billerDTO.getBillerMoreDetails(), "field_mapping_validation", mainRequest);
				responseEntity = genericService.validateStudentNumbers(FIELD_VALUE, mainRequest, billerDTO, audit, formatType);
			} else {
				
				TransferTypeDTO transferTypeDTO = genericService.prepareTransferTypeDataObject(transactionType);
				
				if (transferTypeDTO !=null && transferTypeDTO.getTransactionType()!= null && transferTypeDTO.getTransactionType().length() > 0) {
					JSONObject kk =(JSONObject) new JSONParser().parse(json.toString());
					
					boolean credStatus = genericService.validateUserCredentials(userName, password);
					if (!credStatus) {
						StringBuilder mainResp = new StringBuilder();
						mainResp = new StringBuilder();
						mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
						mainResp.append("<soap:Body>");
						mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
						mainResp.append("<SubmitTransactionResult><![CDATA[<BILL_VALIDATION>");
						mainResp.append("<STATUS>");
						mainResp.append("<VALID>N</VALID>");
						mainResp.append("<DESC>Invalid Credentials</DESC>");
						mainResp.append("</STATUS>");
						mainResp.append("</BILL_VALIDATION>]]></SubmitTransactionResult>");
						mainResp.append("</SubmitTransactionResponse>");
						mainResp.append("</soap:Body>");
						mainResp.append("</soap:Envelope>");
						return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.INTERNAL_SERVER_ERROR);
					}
					responseEntity = genericService.billerPayment(temRequestXml, audit, kk, transferTypeDTO, formatType);
				} else {
					try {
						responseEntity = genericService.processCBZAPI(payloadTransaction, audit, userName, password);
					} catch (Exception e) {
						e.printStackTrace();
						StringBuilder mainResp = new StringBuilder();
						mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
						mainResp.append("<soap:Body>");
						mainResp.append("<SubmitTransactionResponse>");
						mainResp.append("<SubmitTransactionResult><![CDATA[Please enter valid data]]</SubmitTransactionResult>");
						mainResp.append("</SubmitTransactionResponse>");
						mainResp.append("</soap:Body>");
						return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.INTERNAL_SERVER_ERROR);
					}
				}  
			}
			auditUtils.auditResponseEntity(responseEntity, audit);
        }
        catch ( Exception e )
        {
			e.printStackTrace();
			logger.error("Exception while processing json2json request. Reason - ", e.getMessage());

			audit.setStatus(e.getMessage());
			audit.setStatusDescription(e.getMessage());

			Long apiEndTime = System.nanoTime();
			long apiTime = TimeUnit.NANOSECONDS.toMillis(apiEndTime - apiStartTime);

			audit.setApiTime(apiTime);
			auditService.saveAudit(audit);
			
			StringBuilder mainResp= new StringBuilder();
			mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
			mainResp.append("<soap:Body>");
			mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
			mainResp.append("<SubmitTransactionResult><![CDATA[<BILL_VALIDATION>");
			mainResp.append("<STATUS>");
			mainResp.append("<VALID>N</VALID>");
			mainResp.append("<DESC><![CDATA[Please enter valid data]]</DESC>");
			mainResp.append("</STATUS>");
			mainResp.append("</BILL_VALIDATION>]]></SubmitTransactionResult>");
			mainResp.append("</SubmitTransactionResponse>");
			mainResp.append("</soap:Body>");
			mainResp.append("</soap:Envelope>");
			audit.setSourceResponse(mainResp.toString());
			audit.setSourceResponseDate(new Date());
			if("json".equals(formatType)) {
				headers.set("Content-Type", "application/json");
				JsonObject mainRespjson = commonUtil.convertPayloadAsJSONObject(mainResp.toString());
				return new ResponseEntity<>(mainRespjson.toString(), headers,HttpStatus.INTERNAL_SERVER_ERROR);
			} else {
	        	return new ResponseEntity<>(mainResp, headers, HttpStatus.INTERNAL_SERVER_ERROR);
			}
		}

		Long apiEndTime = System.nanoTime();
		long apiTime = TimeUnit.NANOSECONDS.toMillis(apiEndTime - apiStartTime);
		audit.setApiTime(apiTime);
		//logger.info(audit.toString());
		auditService.saveAudit(audit);
		return responseEntity;
	} 
	
}