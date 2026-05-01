package com.finscape.jsontransformer.service;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.apache.commons.lang3.StringUtils;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finscape.jsontransformer.freemarker.TemplateManager;
import com.finscape.commonlib.dto.OrchestrationDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.HTTPMethod;
import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.model.OrchestrationAudit;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.repository.IpWhitelistRepository;
import com.finscape.commonlib.repository.OrchestrationAuditRepository;
import com.finscape.commonlib.repository.ServiceDefinitionRepository;

@Service("orchestrationService")
public class OrchestrationService {

	static Logger logger = LoggerFactory.getLogger(OrchestrationService.class);

	@Autowired
	private OrchestrationAuditRepository orchAuditRepository;

	@Autowired
	private ServiceDefinitionRepository repository;

	@Value("${json2jsonBaseUrl}")
	private String json2jsonBaseUrl;

	@Value("${json2xmlBaseUrl}")
	private String json2xmlBaseUrl;

	@Value("${dbAdapterBaseUrl}")
	private String dbAdapterBaseUrl;

	@Autowired
	IpWhitelistRepository ipWhitelistRepository;

	@Autowired
	private RestTemplate restTemplate;

	@Autowired
	private Json2JsonService json2JsonService;

	@Value("${templateFilePath}")
	private String templateFilePath;
	
	public ResponseEntity<String> executeOrchestration(String serviceName, String operationName, Double version,
			List<OrchestrationDTO> list, String payload, AuditTrail audit) {
		logger.info("in executeOrchestration method ");

		ResponseEntity<String> responseEntity = null;
		long start = System.nanoTime();
		ObjectMapper oMapper = new ObjectMapper();

		oMapper.configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES, true);

		OrchestrationAudit orchestrationAudit = new OrchestrationAudit();
		orchestrationAudit.setOrchestrationRequest(payload);
		JSONParser jsonParser = new JSONParser();

		JSONObject mainRequest = null;
		try {
			mainRequest = (JSONObject) jsonParser.parse(payload);
		} catch (ParseException e1) {
			responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Could not process request. Please Enter Valid Payload :: \" "+ e1.getMessage() + "}", HttpStatus.INTERNAL_SERVER_ERROR);
		}

		int apiCount = 0;
		int countWithSkip = 0;
		int apisListSize = list.size();
		String step2Status="";
		String step3Status="";
		String step4Status="";
		String step5Status="";
		
		logger.info("mainRequest is  {} ", mainRequest);

		for (OrchestrationDTO orchestrationDTO : list) {
			apiCount++;
			countWithSkip = apiCount;
			boolean continueFlag=false;

			if (apiCount == 1) {
				orchestrationAudit.setOrchestrationAPI1Request(mainRequest.toString());
			}
			if (apiCount == 2) {
				orchestrationAudit.setOrchestrationAPI2Request(mainRequest.toString());
				if("skip".equals(step2Status)) {
					orchestrationAudit.setOrchestrationAPI2Response(step2Status);
					continue;
				}
			}
			if (apiCount == 3) {
				orchestrationAudit.setOrchestrationAPI3Request(mainRequest.toString());
				if("skip".equals(step3Status)) {
					orchestrationAudit.setOrchestrationAPI3Response(step3Status);
					continue;
				}
			}
			if (apiCount == 4) {
				orchestrationAudit.setOrchestrationAPI4Request(mainRequest.toString());
				if("skip".equals(step4Status)) {
					orchestrationAudit.setOrchestrationAPI4Response(step4Status);
					continue;
				}
			}
			if (apiCount == 5) {
				orchestrationAudit.setOrchestrationAPI5Request(mainRequest.toString());
				if("skip".equals(step5Status)) {
					orchestrationAudit.setOrchestrationAPI5Response(step5Status);
					continue;
				}
			}
			
			try {
				HttpHeaders headers = new HttpHeaders();
				headers.set("Content-Type", "application/json");
				HttpEntity<String> request = new HttpEntity<>(mainRequest.toString(), headers);
				logger.info("Step "+apiCount+" Started **************************************************");
				logger.info("getApiManagerUrl ==== {}, Request {} ", orchestrationDTO.getApiManagerUrl(), request);
				logger.info("PrePostSetLogic == "+orchestrationDTO.getPrePostSetlogic());

				ResponseEntity<String> respObj = restTemplate.exchange(orchestrationDTO.getApiManagerUrl(), HttpMethod.POST, request, String.class);
				JSONObject resBody = new JSONObject();
				if (respObj!=null && respObj.getBody() != null && !respObj.getBody().isEmpty()) {
					
					if(ServiceType.JSON2DB.equals(orchestrationDTO.getServiceType())) {
						
						JSONObject dbRespObjList1 = (JSONObject) jsonParser.parse(respObj.getBody());

						if(dbRespObjList1.get("response") !=null) {
							JSONArray dbRespObjList = (JSONArray) (dbRespObjList1.get("response"));
							for (Object dbRespObj : dbRespObjList) {
								resBody = (JSONObject) dbRespObj;
							}
						}else {
							resBody = (JSONObject) jsonParser.parse(respObj.getBody());
						}
						
					} else {
						resBody = (JSONObject) jsonParser.parse(respObj.getBody());
					}
					
					logger.info("resBody ==== {}, ", resBody);
					
					for (Object key : resBody.keySet()) {
						String keyStr = (String) key;
						Object keyValue = (Object) resBody.get(keyStr);
						mainRequest.put(keyStr, keyValue);
					}
					logger.info("mainRequest is "+apiCount+" {} ", mainRequest);

					if (apiCount == 1) {
						orchestrationAudit.setOrchestrationAPI1Response(resBody.toString());
						orchestrationAudit.setOrchestrationAPI1Status(respObj.getStatusCodeValue());
					}
					if (apiCount == 2) {
						orchestrationAudit.setOrchestrationAPI2Response(resBody.toString());
						orchestrationAudit.setOrchestrationAPI2Status(respObj.getStatusCodeValue());
					}
					if (apiCount == 3) {
						orchestrationAudit.setOrchestrationAPI3Response(resBody.toString());
						orchestrationAudit.setOrchestrationAPI3Status(respObj.getStatusCodeValue());
					}
					if (apiCount == 4) {
						orchestrationAudit.setOrchestrationAPI4Response(resBody.toString());
						orchestrationAudit.setOrchestrationAPI4Status(respObj.getStatusCodeValue());
					}
					if (apiCount == 5) {
						orchestrationAudit.setOrchestrationAPI5Response(resBody.toString());
						orchestrationAudit.setOrchestrationAPI5Status(respObj.getStatusCodeValue());
					}
					
					JSONObject processLogicJson = processBusinessLogic(orchestrationDTO.getPrePostSetlogic(), mainRequest); 
					logger.info("processBusinessLogic is  {} ", processLogicJson);		
					String processStatus ="";
					if(apiCount == apisListSize) {
						if (processLogicJson != null && processLogicJson.containsKey("processStatus")) {
							processStatus = processLogicJson.get("processStatus").toString();
						}
						JSONObject finalResponse = finalManualResponseIfAny(orchestrationDTO.getPrePostSetlogic(), processStatus); 

						if(  finalResponse!=null && finalResponse.toString().length() > 0 ) {
 							System.out.println(" processStatus is "+processStatus+" from file "+orchestrationDTO.getProcessLogicFilename());		
							logger.info( "Validation Failed At ==== " + orchestrationDTO.getApiSequence() + " Level");
							if("SUCCESS".equals(processStatus)) {
								responseEntity = new ResponseEntity<>(finalResponse.toJSONString(), HttpStatus.OK);
							} else {
								responseEntity = new ResponseEntity<>(finalResponse.toJSONString(), HttpStatus.INTERNAL_SERVER_ERROR);
							}
						} else {
							responseEntity = new ResponseEntity<>(mainRequest.toString(), respObj.getHeaders(), respObj.getStatusCode());
						}
					} else {
						if(processLogicJson == null) {
							logger.info( "Validation Failed At ==== " + orchestrationDTO.getApiSequence() + " Level");
							responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Process failed at Level - "+ orchestrationDTO.getApiSequence() + "\"}", HttpStatus.INTERNAL_SERVER_ERROR);
							break;
						} else {
							for (Object key : processLogicJson.keySet()) {
								String keyStr = (String) key;

								try {
									if("step2".equals(keyStr)) {
										step2Status = processLogicJson.get(keyStr).toString();
									}
									if("step3".equals(keyStr)) {
										step3Status = processLogicJson.get(keyStr).toString();
									}
									if("step4".equals(keyStr)) {
										step4Status = processLogicJson.get(keyStr).toString();
									}
									if("step5".equals(keyStr)) {
										step5Status = processLogicJson.get(keyStr).toString();
									} 
									if(processLogicJson.get(keyStr)!=null && processLogicJson.get(keyStr).toString().length()>0) {
										String keyValue = processLogicJson.get(keyStr).toString();
										
										if("skip".equals(keyValue)) {
											countWithSkip++;
										}
										mainRequest.put(keyStr, keyValue);
									}
									
								} catch (Exception e) {
									e.printStackTrace();
								}
							}

							if (processLogicJson.containsKey("processStatus")) {
								processStatus = processLogicJson.get("processStatus").toString();
								System.out.println(" processStatus ==  "+processStatus);		

								if(countWithSkip == list.size()) {
									responseEntity = ResponseEntity.status(respObj.getStatusCode()).headers(respObj.getHeaders()).body(mainRequest.toString());
								}
								
								if("SUCCESS".equals(processStatus)) {
									
										
								} else {
									
									if (orchestrationDTO.getRetryCount() > 0) {
										processStatus= 	retryPorcess(serviceName, operationName, version, orchestrationDTO, mainRequest.toString(), orchestrationAudit, apiCount);
										
										if("SUCCESS".equals(processStatus)) {
											
										} else {
											JSONObject finalResponse = finalManualResponseIfAny(orchestrationDTO.getPrePostSetlogic(), processStatus); 

											if(  finalResponse == null ) {
												finalResponse=new JSONObject();
												if (processLogicJson.containsKey("message")) {
													finalResponse.put("message", processLogicJson.get("message").toString());
												} else {
													finalResponse.put("message", "Process failed at Level - "+ orchestrationDTO.getApiSequence());
												}
												if (processLogicJson != null && processLogicJson.containsKey("status")) {
													finalResponse.put("status", processLogicJson.get("status").toString());
												} else {
													finalResponse.put("status", "fail");
												}
											}
											System.out.println(" processStatus is "+processStatus+" from file "+orchestrationDTO.getProcessLogicFilename());		
											logger.info( "Validation Failed At ==== " + orchestrationDTO.getApiSequence() + " Level");
											responseEntity = new ResponseEntity<>(finalResponse.toString(), HttpStatus.INTERNAL_SERVER_ERROR);
											break;
										}
									} else {
										
										for (Object key : processLogicJson.keySet()) {
											String keyStr = (String) key;
											String keyValue = processLogicJson.get(keyStr).toString();
											if(("step"+(orchestrationDTO.getApiSequence()+1)).equals(keyStr)) {
												if("continue".equals(keyValue)) {
													continueFlag =true;
												}
											}
										}
										if(continueFlag) {
											continue;
										}
										JSONObject finalResponse = finalManualResponseIfAny(orchestrationDTO.getPrePostSetlogic(), processStatus); 

										if(  finalResponse == null ) {
											finalResponse=new JSONObject();
											if (processLogicJson.containsKey("message")) {
												finalResponse.put("message", processLogicJson.get("message").toString());
											} else {
												finalResponse.put("message", "Process failed at Level - "+ orchestrationDTO.getApiSequence());
											}
											if (processLogicJson != null && processLogicJson.containsKey("status")) {
												finalResponse.put("status", processLogicJson.get("status").toString());
											} else {
												finalResponse.put("status", "fail");
											}
										}
										System.out.println(" processStatus is "+processStatus+" from file "+orchestrationDTO.getProcessLogicFilename());		
										logger.info( "Validation Failed At ==== " + orchestrationDTO.getApiSequence() + " Level");
										responseEntity = new ResponseEntity<>(finalResponse.toString(), HttpStatus.INTERNAL_SERVER_ERROR);
										break;
									}
								}
							} else {
								
								JSONObject finalResponse = finalManualResponseIfAny(orchestrationDTO.getPrePostSetlogic(), processStatus); 

								if(  finalResponse == null ) {
									finalResponse=new JSONObject();
									if (processLogicJson.containsKey("message")) {
										finalResponse.put("message", processLogicJson.get("message").toString());
									} else {
										finalResponse.put("message", "Process failed at Level - "+ orchestrationDTO.getApiSequence());
									}
									if (processLogicJson != null && processLogicJson.containsKey("status")) {
										finalResponse.put("status", processLogicJson.get("status").toString());
									} else {
										finalResponse.put("status", "fail");
									}
								}

								System.out.println(" processStatus is null from file "+orchestrationDTO.getProcessLogicFilename());		
								logger.info( "Validation Failed At ==== " + orchestrationDTO.getApiSequence() + " Level");
								responseEntity = new ResponseEntity<>(finalResponse.toString(), HttpStatus.INTERNAL_SERVER_ERROR);
								break;
							}
						}
					}
					
					if (apiCount == 1) {
						orchestrationAudit.setOrchestrationAPI1ProcessStatus(processStatus);
					}
					if (apiCount == 2) {
						orchestrationAudit.setOrchestrationAPI2ProcessStatus(processStatus);
					}
					if (apiCount == 3) {
						orchestrationAudit.setOrchestrationAPI3ProcessStatus(processStatus);
					}
					if (apiCount == 4) {
						orchestrationAudit.setOrchestrationAPI4ProcessStatus(processStatus);
					}
					if (apiCount == 5) {
						orchestrationAudit.setOrchestrationAPI5ProcessStatus(processStatus);
					}
					
					System.out.println(" processLogic json == "+mainRequest);
				}

			} catch (HttpStatusCodeException ex) {
				ex.printStackTrace();
				if (apiCount == 1) {
					orchestrationAudit.setOrchestrationAPI1Response(ex.getResponseBodyAsString());
				}
				if (apiCount == 2) {
					orchestrationAudit.setOrchestrationAPI2Response(ex.getResponseBodyAsString());
				}
				if (apiCount == 3) {
					orchestrationAudit.setOrchestrationAPI3Response(ex.getResponseBodyAsString());
				}
				if (apiCount == 4) {
					orchestrationAudit.setOrchestrationAPI4Response(ex.getResponseBodyAsString());
				}
				if (apiCount == 5) {
					orchestrationAudit.setOrchestrationAPI5Response(ex.getResponseBodyAsString());
				}
 				orchAuditRepository.save(orchestrationAudit);
				logger.error("Failed to execute with service = {}, operation = {}, Reason - {}", orchestrationDTO.getServiceName(), orchestrationDTO.getAppOperationName(), ex.getResponseBodyAsString());
				
				responseEntity = ResponseEntity.status(ex.getRawStatusCode()).headers(ex.getResponseHeaders()).body(ex.getResponseBodyAsString());
				 
				break;			
			}  catch (RestClientResponseException re) {
				re.printStackTrace();
				if (apiCount == 1) {
					orchestrationAudit.setOrchestrationAPI1Response(re.getResponseBodyAsString());
				}
				if (apiCount == 2) {
					orchestrationAudit.setOrchestrationAPI2Response(re.getResponseBodyAsString());
				}
				if (apiCount == 3) {
					orchestrationAudit.setOrchestrationAPI3Response(re.getResponseBodyAsString());
				}
				if (apiCount == 4) {
					orchestrationAudit.setOrchestrationAPI4Response(re.getResponseBodyAsString());
				}
				if (apiCount == 5) {
					orchestrationAudit.setOrchestrationAPI5Response(re.getResponseBodyAsString());
				}
 				orchAuditRepository.save(orchestrationAudit);
				logger.error("Failed to execute with service = {}, operation = {}, Reason - {}", orchestrationDTO.getServiceName(), orchestrationDTO.getAppOperationName(), re.getResponseBodyAsString());

				responseEntity = ResponseEntity.status(re.getRawStatusCode()).headers(re.getResponseHeaders()).body(re.getResponseBodyAsString());
				 
				break;			
			} catch (Exception e) {
				e.printStackTrace();
				if (apiCount == 1) {
					orchestrationAudit.setOrchestrationAPI1Response(e.getMessage().toString());
				}
				if (apiCount == 2) {
					orchestrationAudit.setOrchestrationAPI2Response(e.getMessage().toString());
				}
				if (apiCount == 3) {
					orchestrationAudit.setOrchestrationAPI3Response(e.getMessage().toString());
				}
				if (apiCount == 4) {
					orchestrationAudit.setOrchestrationAPI4Response(e.getMessage().toString());
				}
				if (apiCount == 5) {
					orchestrationAudit.setOrchestrationAPI5Response(e.getMessage().toString());
				}
				orchAuditRepository.save(orchestrationAudit);
				logger.error("Failed to execute with service = {}, operation = {}. Reason - {}", orchestrationDTO.getServiceName(), orchestrationDTO.getAppOperationName(), e.getMessage());
				responseEntity = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Process failed at Level - "+ orchestrationDTO.getApiSequence() + "\"}", HttpStatus.INTERNAL_SERVER_ERROR);
				break;			
			}
		}

		audit.setDestinationResponse(responseEntity.getBody().toString());
		audit.setDestinationResponseDate(new Date());
		audit.setBackendResponseCode(responseEntity.getStatusCodeValue());
		orchestrationAudit.setOrchestrationResponse(responseEntity.getBody().toString());
		orchestrationAudit.setOrchestrationStatus(responseEntity.getStatusCodeValue());
		try {
			orchAuditRepository.save(orchestrationAudit);
		} catch (Exception e) {
			e.printStackTrace();
		}

		long end = System.nanoTime();
		long apiTime = TimeUnit.NANOSECONDS.toMillis(end - start);
		logger.info("Execution took {} ms", apiTime);

		return responseEntity;
	}

	private String retryPorcess(String serviceName, String operationName, Double version,
			OrchestrationDTO orchestrationDTO, String mainRequest, OrchestrationAudit orchestrationAudit, int apiCount) {
		logger.info("in retryPorcess method ");

		String processStatus = "";

		orchestrationAudit.setOrchestrationRequest(mainRequest);
		JSONParser jsonParser = new JSONParser();

		for (int i = 1; i <= orchestrationDTO.getRetryCount(); i++) {
			logger.info("Retry count is = {} ", i);

			if (apiCount == 1) {
				orchestrationAudit.setOrchestrationAPI1Request(mainRequest.toString());
			}
			if (apiCount == 2) {
				orchestrationAudit.setOrchestrationAPI2Request(mainRequest.toString());
			}
			if (apiCount == 3) {
				orchestrationAudit.setOrchestrationAPI3Request(mainRequest.toString());
			}
			if (apiCount == 4) {
				orchestrationAudit.setOrchestrationAPI4Request(mainRequest.toString());
			}
			if (apiCount == 5) {
				orchestrationAudit.setOrchestrationAPI5Request(mainRequest.toString());
			}

			try {
				logger.info("mainRequest is  {} ", mainRequest);
				HttpHeaders headers = new HttpHeaders();
				headers.set("Content-Type", "application/json");
				HttpEntity<String> request = new HttpEntity<>(mainRequest.toString(), headers);

				logger.info("getProcessLogicFilename is {}, Retry Count = {}", orchestrationDTO.getProcessLogicFilename(), orchestrationDTO.getRetryCount());

				logger.info("getApiManagerUrl ==== {}, Request {} ", orchestrationDTO.getApiManagerUrl(), request);

				ResponseEntity<String> respObj = restTemplate.exchange(orchestrationDTO.getApiManagerUrl(), HttpMethod.POST, request, String.class);
				JSONObject resBody = new JSONObject();
				if (respObj.getBody() != null && !respObj.getBody().isEmpty()) {

					resBody = (JSONObject) jsonParser.parse(respObj.getBody());

					if (apiCount == 1) {
						orchestrationAudit.setOrchestrationAPI1Response(resBody.toString());
						orchestrationAudit.setOrchestrationAPI1Status(respObj.getStatusCodeValue());
					}
					if (apiCount == 2) {
						orchestrationAudit.setOrchestrationAPI2Response(resBody.toString());
						orchestrationAudit.setOrchestrationAPI2Status(respObj.getStatusCodeValue());
					}
					if (apiCount == 3) {
						orchestrationAudit.setOrchestrationAPI3Response(resBody.toString());
						orchestrationAudit.setOrchestrationAPI3Status(respObj.getStatusCodeValue());
					}
					if (apiCount == 4) {
						orchestrationAudit.setOrchestrationAPI4Response(resBody.toString());
						orchestrationAudit.setOrchestrationAPI4Status(respObj.getStatusCodeValue());
					}
					if (apiCount == 5) {
						orchestrationAudit.setOrchestrationAPI5Response(resBody.toString());
						orchestrationAudit.setOrchestrationAPI5Status(respObj.getStatusCodeValue());
					}
					JSONObject processLogicJson = processLogicTemplates(serviceName, operationName, version, orchestrationDTO.getProcessLogicFilename(), mainRequest.toString()); 
					logger.info("processLogicJson is  {} ", processLogicJson);		
				
					if(processLogicJson != null) {
						if (processLogicJson.containsKey("processStatus")) {
							processStatus = processLogicJson.get("processStatus").toString();
							System.out.println(" processStatus ==  "+processStatus);		
							
							if("SUCCESS".equals(processStatus)) {
								break;
							}  
						} 
					}
					
					if (apiCount == 1) {
						orchestrationAudit.setOrchestrationAPI1ProcessStatus(processStatus);
					}
					if (apiCount == 2) {
						orchestrationAudit.setOrchestrationAPI2ProcessStatus(processStatus);
					}
					if (apiCount == 3) {
						orchestrationAudit.setOrchestrationAPI3ProcessStatus(processStatus);
					}
					if (apiCount == 4) {
						orchestrationAudit.setOrchestrationAPI4ProcessStatus(processStatus);
					}
					if (apiCount == 5) {
						orchestrationAudit.setOrchestrationAPI5ProcessStatus(processStatus);
					}
					
					System.out.println(" processLogic json == "+mainRequest);
				}

			} catch (Exception e) {
				if (apiCount == 1) {
					orchestrationAudit.setOrchestrationAPI1Response(e.getMessage().toString());
				}
				if (apiCount == 2) {
					orchestrationAudit.setOrchestrationAPI2Response(e.getMessage().toString());
				}
				if (apiCount == 3) {
					orchestrationAudit.setOrchestrationAPI3Response(e.getMessage().toString());
				}
				if (apiCount == 4) {
					orchestrationAudit.setOrchestrationAPI4Response(e.getMessage().toString());
				}
				if (apiCount == 5) {
					orchestrationAudit.setOrchestrationAPI5Response(e.getMessage().toString());
				}

				logger.error("Failed to execute with service = {}, operation = {}. Reason - {}", orchestrationDTO.getServiceName(), orchestrationDTO.getAppOperationName(), e.getMessage());
			}
		}
		return processStatus;
	}
	
	public List<OrchestrationDTO> prepareDataObject(String serviceName, String operationName, Double version) {
		List<OrchestrationDTO> list = new ArrayList<>();
		try {
			
			List<Object[]> results = repository.retrieveOrchestrationServiceDetails(serviceName, operationName, version);
			Iterator itr = results.iterator();
			while (itr.hasNext()) {
				Object result[] = (Object[]) itr.next();
				OrchestrationDTO dto = new OrchestrationDTO();
				dto.setServiceName(serviceName);
				dto.setAppOperationName(operationName);
				dto.setVersion(version);
				dto.setServiceID(result[0] != null ? (String) result[0] : null);
				dto.setOperationID(result[1] != null ? (String) result[1] : null);
                dto.setHttpMethod(HTTPMethod.POST);                
				dto.setOrchServiceId(result[2] != null ? (String) result[2] : null);
				dto.setOrchOperationId(result[3] != null ? (String) result[3] : null);
				dto.setApiSequence(result[4] != null ? (Integer) result[4] : null);
				dto.setRetryCount( result[5] != null ? (Integer )result[5] : null);
				dto.setProcessLogicFilename(result[6] != null ? (String) result[6] : null);
				dto.setServiceType(result[7] != null ? (ServiceType) result[7] : null);
				dto.setOrchServiceName(result[8] != null ? (String) result[8] : null);
				dto.setOrchOperationName(result[9] != null ? (String) result[9] : null);
				dto.setOrchVersion(result[10] != null ? (Double) result[10] : null);
				dto.setPrePostSetlogic( result[11] != null ? (String) result[11] : null);
				
				if(dto.getServiceType().equals(ServiceType.JSON2JSON )) {
					dto.setApiManagerUrl(json2jsonBaseUrl+"/"+dto.getOrchServiceName()+"/"+dto.getOrchOperationName()+"/"+dto.getOrchVersion());
				}
				if(dto.getServiceType().equals(ServiceType.JSON2XML )) {
					dto.setApiManagerUrl(json2xmlBaseUrl+"/"+dto.getOrchServiceName()+"/"+dto.getOrchOperationName()+"/"+dto.getOrchVersion());
				}
				if(dto.getServiceType().equals(ServiceType.JSON2DB )) {
					dto.setApiManagerUrl(dbAdapterBaseUrl+"/"+dto.getOrchServiceName()+"/"+dto.getOrchOperationName()+"/"+dto.getOrchVersion());
				}
				list.add(dto);
			}

		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}
		return list;
	}

	private JSONObject processLogicTemplates(String serviceName, String operationName, Double version,
			String ftlFileName, String requestDetails) {

		JSONObject json = null;
		TemplateManager templateManager = new TemplateManager();

		try {
			String path = templateFilePath + File.separator + serviceName + "_" + version + File.separator + operationName;
			templateManager.setTemplateDirectory(path);

			if (ftlFileName != null && ftlFileName.length() > 0) {
				json = new JSONObject();
				String processFeilds = json2JsonService.applyFtl(requestDetails, ftlFileName, templateManager);
				JSONParser parser = new JSONParser();
				json = (JSONObject) parser.parse(processFeilds);
			}

		} catch (Exception e) {
			logger.error("Unable to get services at processLogic == :: ", e);
		}
		return json;
	}

	private JSONObject processBusinessLogic(String prePostSetdata, JSONObject payload) {
		String apiStatus = "FAIL";
		try {
			payload.put("processStatus", "FAIL");

			JSONParser jsonParser = new JSONParser();
			logger.info(" payload for processBusinessLogicis {} ", payload);
			if (StringUtils.isNoneBlank(prePostSetdata, payload.toString())) {
				JSONArray prePostjson;

				prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						System.out.println("json == "+json);
						String validationKey = json.get("validationKey").toString();
						String fieldName = json.get("fieldName").toString();
						String value = "";
						if(json.get("value")!=null) {
							value = json.get("value").toString();
						}
						
						// Below if condition is to find out the status
						if (json.containsValue("success_indicator_param")) {
							for (Object key : payload.keySet()) {
								String keyStr = (String) key;
								Object keyValue = payload.get(keyStr);
								
								if (keyValue instanceof JSONObject) {
									
									JSONObject payload2 = (JSONObject) payload.get(keyStr);

									for (Object key2 : payload2.keySet()) {
										 
										String keyStr2 = (String) key2;
										Object keyValue2 = payload2.get(keyStr2);

										if (keyValue2 instanceof JSONObject) {
											JSONObject payload3 = (JSONObject) payload2.get(keyStr2);

											for (Object key3 : payload3.keySet()) {
												 
												String keyStr3 = (String) key3;
												Object keyValue3 = payload3.get(keyStr3);
												
												if (keyValue3 instanceof JSONObject) {
													JSONObject payload4 = (JSONObject) payload3.get(keyStr3);
													
													for (Object key4 : payload4.keySet()) {
														 
														String keyStr4 = (String) key4;
														Object keyValue4 = payload4.get(keyStr4);
														
														if (keyValue4 instanceof JSONObject) {
															JSONObject payload5 = (JSONObject) payload4.get(keyStr4);
															
															for (Object key5 : payload5.keySet()) {
																 
																String keyStr5 = (String) key5;
																Object keyValue5 = payload4.get(keyStr5);
																
																if (keyValue5 instanceof JSONObject) {
																	JSONObject payload6 = (JSONObject) payload5.get(keyStr5);
																} else {

																	if (keyStr5.equals(fieldName)) {
																		if ("data_exists".equals(validationKey)) {
																			if (keyValue != null && keyValue.toString().length() > 0) {
																				payload.put("processStatus", "SUCCESS");
																				apiStatus = "SUCCESS";
																			}
																		}
																		if ("equals".equals(validationKey)) {
																			if (value.equals(keyValue)) {
																				payload.put("processStatus", "SUCCESS");
																				apiStatus = "SUCCESS";
																			}
																		}
																		if("contains".equals(validationKey)) {
																			if (payload.containsValue(value)) {
																				payload.put("processStatus", "SUCCESS");
																				apiStatus="SUCCESS";
																			}
																		}
																		if("greater_than".equals(validationKey)) {
																			//System.out.println("11value == "+value+", keyValue == "+keyValue);
																			if(value!=null && value.length()>0 && keyValue.toString()!=null && keyValue.toString().length()>0) {
																				if (Integer.parseInt(value) < (Integer.parseInt(keyValue.toString()))) {
																					payload.put("processStatus", "SUCCESS");
																					apiStatus = "SUCCESS";
																				}
																			} else {
																				payload.put("processStatus", "FAIL");
																				apiStatus = "FAIL";
																			}
																		}

																	}
																} 
															}
														} else {

															if (keyStr4.equals(fieldName)) {
																if ("data_exists".equals(validationKey)) {
																	if (keyValue4 != null && keyValue4.toString().length() > 0) {
																		payload.put("processStatus", "SUCCESS");
																		apiStatus = "SUCCESS";
																	}
																}
																if ("equals".equals(validationKey)) {
																	if (value.equals(keyValue4)) {
																		payload.put("processStatus", "SUCCESS");
																		apiStatus = "SUCCESS";
																	}
																}
																if("contains".equals(validationKey)) {
																	if (payload.containsValue(keyValue4)) {
																		payload.put("processStatus", "SUCCESS");
																		apiStatus="SUCCESS";
																	}
																}
																if("greater_than".equals(validationKey)) {
																	//System.out.println("22value == "+value+", keyValue == "+keyValue4);
																	if(value!=null && value.length()>0 && keyValue4.toString()!=null && keyValue4.toString().length()>0) {
																		if (Integer.parseInt(value) < (Integer.parseInt(keyValue4.toString()))) {
																			payload.put("processStatus", "SUCCESS");
																			apiStatus = "SUCCESS";
																		}
																	} else {
																		payload.put("processStatus", "FAIL");
																		apiStatus = "FAIL";
																	}
																}

															}
														} 
													}
												} else {

													if (keyStr3.equals(fieldName)) {
														if ("data_exists".equals(validationKey)) {
															if (keyValue3 != null && keyValue3.toString().length() > 0) {
																payload.put("processStatus", "SUCCESS");
																apiStatus = "SUCCESS";
															}
														}
														if ("equals".equals(validationKey)) {
															if (value.equals(keyValue3.toString())) {
																payload.put("processStatus", "SUCCESS");
																apiStatus = "SUCCESS";
															}
														}
														if("greater_than".equals(validationKey)) {
															//System.out.println("33value == "+value+", keyValue == "+keyValue3);
															
															if(value!=null && value.length()>0 && keyValue3.toString()!=null && keyValue3.toString().length()>0) {
																if (Integer.parseInt(value) < (Integer.parseInt(keyValue3.toString()))) {
																	payload.put("processStatus", "SUCCESS");
																	apiStatus = "SUCCESS";
																}
															} else {
																payload.put("processStatus", "FAIL");
																apiStatus = "FAIL";
															}
															
														}
														if("contains".equals(validationKey)) {
															if (payload.containsValue(keyValue3)) {
																payload.put("processStatus", "SUCCESS");
																apiStatus="SUCCESS";
															}
														}

													}
												} 
											}
										} else if (keyValue2 instanceof JSONArray) {
											JSONArray payloadArray1  = (JSONArray) jsonParser.parse(payload2.get(keyStr2).toString());

											for (Object info1 : payloadArray1) {
												JSONObject payload5 = (JSONObject) info1;
																								
												for (Object key5 : payload5.keySet()) {
													 
													String keyStr5 = (String) key5;
													Object keyValue5 = payload5.get(keyStr5);
													
													if (keyValue5 instanceof JSONArray) {
														
														JSONArray payloadArray2= (JSONArray) jsonParser.parse(payload5.get(keyStr5).toString());

														for (Object info2 : payloadArray2) {
															JSONObject payload7 = (JSONObject) info2;
															
															for (Object key7 : payload7.keySet()) {
																String keyStr7 = (String) key7;
																
																if (keyStr7.equals(fieldName)) {
																	if ("data_exists".equals(validationKey)) {
																		if (keyValue != null && keyValue.toString().length() > 0) {
																			payload.put("processStatus", "SUCCESS");
																			apiStatus = "SUCCESS";
																		}
																	}
																	if ("equals".equals(validationKey)) {
																		if (value.equals(keyValue)) {
																			payload.put("processStatus", "SUCCESS");
																			apiStatus = "SUCCESS";
																		}
																	}
																	if("greater_than".equals(validationKey)) {
																		//System.out.println("44value == "+value+", keyValue == "+keyValue);
																		if(value!=null && value.length()>0 && keyValue.toString()!=null && keyValue.toString().length()>0) {
																			if (Integer.parseInt(value) < (Integer.parseInt(keyValue.toString()))) {
																				payload.put("processStatus", "SUCCESS");
																				apiStatus = "SUCCESS";
																			}
																		} else {
																			payload.put("processStatus", "FAIL");
																			apiStatus = "FAIL";
																		}
																	}
																	if("contains".equals(validationKey)) {
																		if (payload7.containsValue(value)) {
																			payload.put("processStatus", "SUCCESS");
																			apiStatus="SUCCESS";
																		}
																	}
																}
															}
														}
													}
												}
											}
										} else {
											if (keyStr.equals(fieldName)) {
												if ("data_exists".equals(validationKey)) {
													if (keyValue != null && keyValue.toString().length() > 0) {
														payload.put("processStatus", "SUCCESS");
														apiStatus = "SUCCESS";
													}
												}
												if ("equals".equals(validationKey)) {
													if (value.equals(keyValue)) {
														payload.put("processStatus", "SUCCESS");
														apiStatus = "SUCCESS";
													}
												}
												if("greater_than".equals(validationKey)) {
													System.out.println("55value == "+value+", keyValue == "+keyValue);
													if(value!=null && value.length()>0 && keyValue.toString()!=null && keyValue.toString().length()>0) {
														if (Integer.parseInt(value) < (Integer.parseInt(keyValue.toString()))) {
															payload.put("processStatus", "SUCCESS");
															apiStatus = "SUCCESS";
														}
													} else {
														payload.put("processStatus", "FAIL");
														apiStatus = "FAIL";
													}
												}
												if("contains".equals(validationKey)) {
													if (payload.containsValue(value)) {
														payload.put("processStatus", "SUCCESS");
														apiStatus="SUCCESS";
													}
												}

											}
										} 
									}
								} else {
									if (keyStr.equals(fieldName)) {
										if ("data_exists".equals(validationKey)) {
											if (keyValue != null && keyValue.toString().length() > 0) {
												payload.put("processStatus", "SUCCESS");
												apiStatus = "SUCCESS";
											}
										}
										if ("equals".equals(validationKey)) {
											if (value.equals(keyValue)) {
												payload.put("processStatus", "SUCCESS");
												apiStatus = "SUCCESS";
											}
										}
										if("greater_than".equals(validationKey)) {
											System.out.println("66value == "+value+", keyValue == "+keyValue);
											if(value!=null && value.length()>0 && keyValue.toString()!=null && keyValue.toString().length()>0) {
												if (Integer.parseInt(value) < (Integer.parseInt(keyValue.toString()))) {
													payload.put("processStatus", "SUCCESS");
													apiStatus = "SUCCESS";
												}
											} else {
												payload.put("processStatus", "FAIL");
												apiStatus = "FAIL";
											}
										}
										if("contains".equals(validationKey)) {
											if (payload.containsValue(value)) {
												payload.put("processStatus", "SUCCESS");
												apiStatus="SUCCESS";
											}
										}

									}
								}
							} 
						}						
					}
					
					// Below if condition is to find out the next active steps
					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						String validationKey = json.get("validationKey").toString();
						String fieldName = json.get("fieldName").toString();
						String value = "";
						if(json.get("value")!=null) {
							value = json.get("value").toString();
						}
						if (json.containsValue("skip_next_apis")) {
							
							if(apiStatus.equalsIgnoreCase( validationKey )) {
								payload.put(fieldName, value);
							}
						}
						if (json.containsValue("add_response_fields")) {
							
							if(apiStatus.equalsIgnoreCase( validationKey )) {
								payload.put(fieldName, value);
							}
						}
					}
				}
			}
			
		} catch (ParseException e) {
			e.printStackTrace();
		}
		return payload;
	}
	
	private JSONObject finalManualResponseIfAny(String prePostSetdata, String processStatus) {
		JSONObject payload = null;
		try {
			JSONParser jsonParser = new JSONParser();
			logger.info(" payload for processBusinessLogicis {} ", payload);
			if (StringUtils.isNoneBlank(prePostSetdata)) {
				JSONArray prePostjson;

				prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {
					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						String validationKey = json.get("validationKey").toString();
						String fieldName = json.get("fieldName").toString();
						String value = json.get("value").toString();

						if (json.containsValue("add_response_fields")) {
							if (processStatus.equalsIgnoreCase(validationKey)) {
								if(payload==null) {
									 payload = new JSONObject();
								}
								payload.put(fieldName, value);
							}
						}
					}
				}
			}

		} catch (ParseException e) {
			e.printStackTrace();
		}
		return payload;
	}
	
	public List<IPWhitelistEntity> existsByIP(String ipAddress)
	{
		List<IPWhitelistEntity> list = new ArrayList<>();
		try {

			List<Object[]> results = ipWhitelistRepository.fetchIPDetails(ipAddress);
			Iterator itr = results.iterator();
			while (itr.hasNext()) {
				IPWhitelistEntity ipwhitelistEntity = new IPWhitelistEntity();
				Object result[] = (Object[]) itr.next();
				ipwhitelistEntity.setId(result[0] != null ? (Integer) result[0] : null);
				ipwhitelistEntity.setChannelId(result[1] != null ? (String) result[1] : null);
				ipwhitelistEntity.setServiceId( result[2] != null ? (String) result[2] : null);
				ipwhitelistEntity.setOperationId( result[3] != null ? (String) result[3] : null);
				ipwhitelistEntity.setBasicAuthId( result[4] != null ? (Integer) result[4] : null);
				ipwhitelistEntity.setIpDetails( result[5] != null ? (String) result[5] : null);
				list.add(ipwhitelistEntity);
			}
		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}
		return list;
	}
	
	
	
}