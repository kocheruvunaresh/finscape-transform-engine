package com.finscape.dbadapter.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import com.finscape.dbadapter.freemarker.JsonUtil;
import com.finscape.dbadapter.freemarker.TemplateManager;
import com.finscape.dbadapter.utils.CommonUtil;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.exception.CustomDatabaseAdapterException;
import com.finscape.commonlib.exception.RecordNotFoundException;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.model.Pagination;
import com.finscape.commonlib.model.StatusType;
import com.finscape.commonlib.repository.ChannelOperationRepository;
import com.finscape.commonlib.repository.DatamanagerCommon;
import com.finscape.commonlib.repository.IpWhitelistRepository;
import com.finscape.commonlib.repository.ServiceDefinitionRepository;

import freemarker.ext.beans.BeansWrapperBuilder;
import freemarker.template.Configuration;
import freemarker.template.TemplateHashModel;

@Service
public class DatabaseAdapterService {

	Logger logger = LoggerFactory.getLogger(DatabaseAdapterService.class);

	@Autowired
    private ServiceDefinitionRepository repository;
	
	@Autowired
	private ChannelOperationRepository channelOperationRepository;

    @Autowired
    private DatamanagerCommon datamanagerCommon;
    
	@Autowired
	private IpWhitelistRepository ipWhitelistRepository;
	
	@Autowired
	private CommonUtil commonUtil;
	
	public String processRequest(Pagination pagination, String payload, ServiceDefinitionDTO service, AuditTrail audit)
			throws RecordNotFoundException, CustomDatabaseAdapterException, ParseException {
        if ( service != null ) {
            logger.info("Service Name = {}", service.getServiceName());
            if (!service.getStatus().equals(StatusType.ACTIVE)) {
                logger.error("Service : {} is not in the active state.", service.getServiceName() );
                throw new RecordNotFoundException("Service does not exist!");
            }
        } else {
            logger.error("Service : {} not found!!!", service.getServiceID() );
            throw new RecordNotFoundException("Service is invalid!!");
        }
        audit.setServiceType(service.getServiceType().name());
        logger.info("Started the execution for the {}", service.getServiceName());
        return processDatabaseAdapter(pagination, payload, service, audit);
    }

    public String processDatabaseAdapter(Pagination pagination, String payload, ServiceDefinitionDTO service, AuditTrail audit) throws CustomDatabaseAdapterException, ParseException {
        logger.info("DatabaseDetails = {}", service.getDatabaseDetails());
        
         List<Map<String, String>> response =invokeDatabaseAdapter(pagination, payload, audit, service);

         return JSONArray.toJSONString(response);
    }

	public List<Map<String, String>> invokeDatabaseAdapter(Pagination pagination, String payload, AuditTrail audit,
	        ServiceDefinitionDTO service) throws CustomDatabaseAdapterException, ParseException {
	    List<Map<String, String>> response = null;
        logger.info("Input json = {}", payload);

        JSONParser parser = new JSONParser();
        JSONObject json = (JSONObject) parser.parse(payload);
        if( "procedure".equalsIgnoreCase( pagination.getOperationType() ) ) {
            response = datamanagerCommon.executeStoredProcedure( json, service ,audit);
        }
        else {
        	
			boolean useParamsWHERCLAUSEOnly = checkDisplayStatus(service.getPrePostSetdata(), "Use_Params_WHERCLAUSE_Only");

        	String query = service.getQuery();
            logger.info("query is ", query);
            try {
				String selectPart = "";
				String whereConditionString = "";

				if (query.indexOf("where") > 0) {
					selectPart = query.substring(0, query.indexOf("where"));
					whereConditionString = query.substring(query.indexOf("where"), query.length());
				}
				if (query.indexOf("WHERE") > 0) {
					selectPart = query.substring(0, query.indexOf("WHERE"));
					whereConditionString = query.substring(query.indexOf("WHERE"), query.length());
				}                

				if(selectPart.length()==0) {
					whereConditionString = query;
				}
				if ("insert".equalsIgnoreCase(pagination.getOperationType())) {
					whereConditionString = query;
				}
    	    	
				if(!useParamsWHERCLAUSEOnly) {
	    			for (Object key1 : json.keySet()) {
	    				String keyStr1 = (String) key1;
	    				Object keyValue1 = json.get(keyStr1);
	
	    				if (keyValue1 instanceof JSONObject) {
	    					JSONObject payload2 = (JSONObject) json.get(keyStr1);
	
	    					for (Object key2 : payload2.keySet()) {
	    						String keyStr2 = (String) key2;
	    						Object keyValue2 = payload2.get(keyStr2);
	    						if (keyValue2 instanceof JSONObject) {
	
	    								JSONObject payload3 = (JSONObject) payload2.get(keyStr2);
			
		    	    					for (Object key3 : payload3.keySet()) {
		    	    						String keyStr3 = (String) key3;
		    	    						Object keyValue3 = payload3.get(keyStr3);
		    	    						if (keyValue3 instanceof JSONObject) {
		    	    							//replaceQueryWithDate(query, (JSONObject) keyValue1);
		    	    						} else {
		    	    							if (query.contains(keyStr3)) {
		    	    								selectPart = selectPart.replaceAll("\\b"+keyStr3+"\\b", "'" + keyValue3 + "'");
		    	    							}
		    	    						}
		    	    					}
	    						} else {
	    							if (query.contains(keyStr2)) {
	    								selectPart = selectPart.replaceAll("\\b"+keyStr2+"\\b", "'" + keyValue2 + "'");
	    							}
	    						}
	    					}
	    				} else {
	    					if (query.contains(keyStr1)) {
	    						selectPart = selectPart.replaceAll("\\b"+keyStr1+"\\b", "'" + keyValue1 + "'");
	    					}
	    				}
	    			}
    			}
				
    			for (Object key1 : json.keySet()) {
    				String keyStr1 = (String) key1;
    				Object keyValue1 = json.get(keyStr1);

    				if (keyValue1 instanceof JSONObject) {
    					JSONObject payload2 = (JSONObject) json.get(keyStr1);

    					for (Object key2 : payload2.keySet()) {
    						String keyStr2 = (String) key2;
    						Object keyValue2 = payload2.get(keyStr2);
    						if (keyValue2 instanceof JSONObject) {

    								JSONObject payload3 = (JSONObject) payload2.get(keyStr2);
		
	    	    					for (Object key3 : payload3.keySet()) {
	    	    						String keyStr3 = (String) key3;
	    	    						Object keyValue3 = payload3.get(keyStr3);
	    	    						if (keyValue3 instanceof JSONObject) {
	    	    							//replaceQueryWithDate(query, (JSONObject) keyValue1);
	    	    						} else {
	    	    							if (query.contains(keyStr3)) {
	    	    								whereConditionString = whereConditionString.replaceAll("\\b"+keyStr3+"\\b", "'" + keyValue3 + "'");
	    	    							}
	    	    						}
	    	    					}
    						} else {
    							if (query.contains(keyStr2)) {
    								whereConditionString = whereConditionString.replaceAll("\\b"+keyStr2+"\\b", "'" + keyValue2 + "'");
    							}
    						}
    					}
    				} else {
    					if (query.contains(keyStr1)) {
    						whereConditionString = whereConditionString.replaceAll("\\b"+keyStr1+"\\b", "'" + keyValue1 + "'");
    					}
    				}
    			}
    			query = selectPart + whereConditionString;
    		} catch (Exception e) {
    			query = service.getQuery();
    		}

			StringBuilder queryToRun = new StringBuilder(query);
            
            if("select".equalsIgnoreCase(pagination.getOperationType())) {
            	if (pagination != null && pagination.getIsPaginationRequired()!=null && pagination.getIsPaginationRequired().equalsIgnoreCase("true")) {
                    if (service.getDatabaseType().equalsIgnoreCase("oracle")) {
                        queryToRun.append(" OFFSET ").append(pagination.getToPage()).append(" ROWS FETCH NEXT ").append(pagination.getFromPage()).append(" ROWS ONLY");
                    } else if (service.getDatabaseType().equalsIgnoreCase("mysql")) {
                        queryToRun.append(" limit ").append(pagination.getFromPage()).append(" ,").append(pagination.getToPage());
                    }else if (service.getDatabaseType().equalsIgnoreCase("postgres")) {
                        queryToRun.append(" limit ").append(pagination.getFromPage()).append(" offset ").append(pagination.getToPage());
                    }
                }
                logger.info("Destination queryToRun ==>{}", queryToRun.toString());
                audit.setDestinationRequest(queryToRun.toString());
                audit.setDestinationRequestDate(new Date());
                response = datamanagerCommon.getListByQuery(queryToRun.toString(), service, audit);
                logger.info("Destination  response ==>{}", response);
                logger.info("json array  ==>{}", JSONArray.toJSONString(response));
            } else if("delete".equalsIgnoreCase(pagination.getOperationType()) ) {
                logger.info("Destination queryToRun ==>{}", queryToRun.toString());
                response = datamanagerCommon.deleteQuery(queryToRun.toString(), service, audit);
                logger.info("Destination response ==>{}", response);
    	    } else if("insert".equalsIgnoreCase(pagination.getOperationType()) ) {
    	        logger.info("Destination queryToRun ==>{}", queryToRun.toString());
    	        response = datamanagerCommon.insertQuery(queryToRun.toString(), service, pagination.getOperationType(), audit);
    	        logger.info("Destination response ==>{}", response);
    	    }
        }
        audit.setDestinationResponse(response.toString());
        audit.setDestinationResponseDate(new Date());
        return response;
    }
	
    @Cacheable( value = "DBAdapterServiceDetails",
			key=" #root.methodName + #serviceName + #operationName + #version", 
			unless = "#serviceName==null or #serviceName.length()==0 or #operationName==null or #operationName.length()==0 or #version==null" )
    public List< Object[] > retrieveDBAdapterServiceDetails(String serviceName, String operationName, double version) {
        return repository.retrieveDBAdapterServiceDetails(serviceName, operationName, version);
    }

	@Cacheable(value = "ChannelOperationByKey", key = " #root.methodName + #apiKey", unless = "#apiKey==null or #apiKey.length()==0")
	public List<Object[]> retrieveChannelDetails(String apiKey) {
		return channelOperationRepository.retrieveChannelDetails(apiKey);
	}

	public String processBusinessLogic(String prePostSetdata, String type) {
		String fieldValue = "";
		try {
			JSONParser jsonParser = new JSONParser();
			if (StringUtils.isNoneBlank(prePostSetdata, type.toString())) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						String reqRespType = json.get("reqRespType").toString();
						if (reqRespType.equals(type)) {
							if(json.get("value")!=null && json.get("value").toString().length()>0) {
								String value = json.get("value").toString();
								fieldValue = value;
							}
							break;
						}
					}
				}
			}

		} catch (ParseException e) {
		}
		return fieldValue;
	}

	public boolean checkDisplayStatus(String prePostSetdata, String type) {
		boolean fieldValue = false;
		try {

			JSONParser jsonParser = new JSONParser();
			if (StringUtils.isNoneBlank(prePostSetdata, type.toString())) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						String reqRespType = json.get("reqRespType").toString();
						if (reqRespType.equals(type)) {
							fieldValue = true;
							break;
						}
					}
				}
			}

		} catch (ParseException e) {
		}
		return fieldValue;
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
	
	public String applyFtl(String payload, String ftlFileName, TemplateManager templateManager, ServiceDefinitionDTO definition) throws Exception {
		String output = null;
		try {
			if (payload != null) {
				if(definition.getManualMapping() !=null && definition.getManualMapping()) {
					logger.info("This Block is related to manual mapping. Reason ManualMapping - {}",definition.getManualMapping());
				} else {
					Map<String, Object> data = new HashMap<>();
					data.put("input", payload);
					TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build().getStaticModels();
					data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));
					output = templateManager.processTemplate(ftlFileName, data, templateManager.getTemplateDirectory());
				}
			}
			
		} catch (Exception e) {
			logger.error("Failed to process ftl {} file for request json {}. Reason - {}", ftlFileName, payload, e);
			throw new Exception("Template error occured while processing " + ftlFileName);
		}
		return output;
	}

	public String mapRequestFtl(String json, String ftlFileName, TemplateManager templateManager,
			ServiceDefinitionDTO serviceDefinitionDto) {
		String destinationRequest = null;
		try {
			destinationRequest = applyFtl(json, ftlFileName, templateManager, serviceDefinitionDto);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return destinationRequest;
	}
	
}
