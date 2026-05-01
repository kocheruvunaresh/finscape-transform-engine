package com.finscape.jsontransformer.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

import org.apache.commons.lang3.StringUtils;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.FieldList;
import com.finscape.commonlib.model.HTTPMethod;
import com.finscape.commonlib.model.IPWhitelistEntity;
import com.finscape.commonlib.model.Operation;
import com.finscape.commonlib.model.ServiceDefinition;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.model.SystemType;
import com.finscape.commonlib.repository.AuditRepository;
import com.finscape.commonlib.repository.IpWhitelistRepository;
import com.finscape.commonlib.repository.ServiceDefinitionRepository;
import com.finscape.commonlib.repository.StaticPropertyRepository;

@Service("genericService")
public abstract class APIManagerService {

	Logger logger = LoggerFactory.getLogger(APIManagerService.class);

	@Autowired
	ServiceDefinitionRepository repository;
	
	@Autowired
	StaticPropertyRepository staticPropertyRepository;

	@Autowired
	IpWhitelistRepository ipWhitelistRepository;
	
	@Autowired
	AuditRepository auditRepo;

	ServiceDefinition service;
	
	Operation operation;
	
	Properties props = new Properties();

	public ServiceDefinition getService(String serviceID) {
		return repository.getOne(serviceID);
	}

	protected ServiceDefinition getService() {
		return service;
	}

	protected abstract void logAndAuditSourceRequest(AuditTrail audit, Object requestData,
			StringBuffer sourceRequestMaskPattern) throws Exception;

	protected abstract void logAndAuditDestinationRequest(AuditTrail audit, Object requestData,
			StringBuffer xmlMaskPattern) throws Exception;

	protected abstract void logAndAuditSourceResponse(AuditTrail audit, Object responseData,
			StringBuffer xmlMaskPattern) throws Exception;

	protected abstract void logAndAuditDestinationResponse(AuditTrail audit, Object responseData,
			StringBuffer xmlMaskPattern) throws Exception;

	protected abstract void constructErrorOrWarnInformation(Object responseObj, Object jsonObject,
			List<FieldList> fieldList) throws Exception;

	@SuppressWarnings("unchecked")
	public JSONObject getServiceAndOperationIdsByNames(String serviceName, String operationName, String version) {
		JSONObject json = null;
		try {
			ServiceDefinition definition = repository.findServiceDefinitionByNameAndVersion(serviceName,
					Double.valueOf(version));
			if (definition != null) {
				json = new JSONObject();
				json.put("serviceId", definition.getServiceID());
				Optional<Operation> opr = definition.getOperations().stream()
						.filter(op -> op.getAppOperationName() != null
								&& operationName.equalsIgnoreCase(op.getAppOperationName()))
						.findFirst();
				if (opr.isPresent()) {
					json.put("operationId", opr.get().getOperationId());
				} else {
					json = null;
				}
			}
		} catch (Exception e) {
			logger.error("error at  findServiceDefinitionByNameAndVersion ", e);
		}
		return json;
	}

	public String isNull(String str) {
		return (str == null ? "" : str);
	}
	
	public ServiceDefinitionDTO prepareDataObject( String serviceName, String operationName, Double version, AuditTrail audit )
    {
        ServiceDefinitionDTO dto = null;

        Map<String, String> staticPropertyMap =findAllStaticProperties();
    		
        try
        {
            List<Object[]> results = repository.retrieveJSONAdapterServiceDetails(serviceName, operationName,version);
            if( results != null && results.size()>0) 
            {
                Object[] result = results.get( 0 );
                dto = new ServiceDefinitionDTO();
                dto.setServiceName( serviceName );
                dto.setAppOperationName( operationName );
                dto.setVersion( version );
                dto.setServiceType( ServiceType.JSON2JSON );
                
                dto.setServiceID( result[0] != null ? (String) result[0] : null );
                dto.setOperationID( result[1] != null ? (String) result[1] : null );
                dto.setBackendSystem(  result[2] != null ? ((SystemType) result[2]).value() : null  );
                if(result[3] != null ) {
                    HTTPMethod httpMethod = result[3] != null ? (HTTPMethod) result[3] : null  ;
                    dto.setHttpMethod(httpMethod.toString());
                } else {
                    dto.setHttpMethod("POST");
                }
                dto.setDestinationRequestFileName( result[4] != null ? (String) result[4] : null );
                dto.setSourceResponseFileName( result[5] != null ? (String) result[5] : null );
                dto.setPassword( result[6] != null ? (String) result[6] : null );
                
                dto.setRequestUrl( result[7] != null ? (String) result[7] : null );
                dto.setTokenHeaders( result[8] != null ? (String) result[8] : null );
                dto.setRequestHeaders( result[9] != null ? (String) result[9] : null );
                dto.setAuthorizationType( result[10] != null ? (String) result[10] : null );
                dto.setUserName( result[11] != null ? (String) result[11] : null );
                dto.setTokenUrl( result[12] != null ? (String) result[12] : null );
                dto.setApiName( result[13] != null ? (String) result[13] : null );
                dto.setPathParams( result[14] != null ? (String) result[14] : null );
                dto.setQueryParams( result[15] != null ? (String) result[15] : null );
                dto.setOauthToken( result[16]!=null ? (String) result[16] : null );
                dto.setId( result[17] != null ? (String) result[17] : null );
                dto.setPrePostSetdata( result[18] != null ? (String) result[18] : null );
                dto.setFormUrlEncodedFields( result[19] != null ? (String) result[19] : null );
                dto.setDrServiceUrl( result[20] != null ? (String) result[20] : null );
                dto.setDrTokenURL( result[21] != null ? (String) result[21] : null );
                dto.setEnableDRURL(result[22] != null ? (String) result[22] : null );
                dto.setDbParams(result[24] != null ? (String) result[24] : null );
                dto.setDrStatus( result[25] != null ? (String) result[25] : null );
                dto.setManualMapping( result[26] != null ? (Boolean) result[26] : null );
                dto.setSourceRequestFileData( result[27] != null ? (String) result[27] : null );
                dto.setSourceResponseFileData( result[28] != null ? (String) result[28] : null );
                dto.setDestinationRequestFileData( result[29] != null ? (String) result[29] : null );
                dto.setDestinationResponseFileData(  result[30] != null ? (String) result[30] : null );
                dto.setReqMapping( result[31] != null ? (String) result[31] : null );
                dto.setResMapping( result[32] != null ? (String) result[32] : null );
                dto.setInputFormatType( result[33] != null ? (String) result[33] : null );
                dto.setContentTypeResp( result[34] != null ? (String) result[34] : null );
                
                if(result[23] != null ) {
                    dto.setContentType(result[23] != null ? (String) result[23] : null );
                } 

				if (staticPropertyMap.get("PROXY_ENABLED") != null && "Y".equals(staticPropertyMap.get("PROXY_ENABLED"))) {
					dto.setProxyEnabledStatus(getProxyStatus(dto.getPrePostSetdata(), "USE_PROXY"));
				}
                if(staticPropertyMap.get("PROXY_IP") !=null ) {
                    dto.setProxyIP(staticPropertyMap.get("PROXY_IP"));
                }
                if(staticPropertyMap.get("PROXY_PORT") !=null ) {
                    dto.setProxyPort( Integer.parseInt(staticPropertyMap.get("PROXY_PORT")) );
                }
	            audit.setDrUrlEnabledStatus("NO");
                if ("Y".equals(dto.getDrStatus())) {
					if (dto.getDrServiceUrl() != null && dto.getDrServiceUrl().length() > 0) {
			            audit.setDrUrlEnabledStatus("YES");
			            dto.setRequestUrl(dto.getDrServiceUrl());
					} else {
			            audit.setDrUrlEnabledStatus("DR Service Enabled but URL is empty");
					}
					if (dto.getDrTokenURL() != null && dto.getDrTokenURL().length() > 0) {
						dto.setTokenUrl(dto.getDrTokenURL());
					}
				} else {
					if ("Y".equals(dto.getEnableDRURL())) {
						if (dto.getDrServiceUrl() != null && dto.getDrServiceUrl().length() > 0) {
				            audit.setDrUrlEnabledStatus("YES");
				            dto.setRequestUrl(dto.getDrServiceUrl());
						} else {
				            audit.setDrUrlEnabledStatus("DR Service Enabled but URL is empty");
						}
						if (dto.getDrTokenURL() != null && dto.getDrTokenURL().length() > 0) {
							dto.setTokenUrl(dto.getDrTokenURL());
						}
					}
				}

            }
        }
        catch ( Exception e )
        {
            logger.error( "Unable to get services due to :: ", e );
        }
        return dto;
    }
	
	public ServiceDefinitionDTO prepareISODataObject( String serviceName, String operationName, Double version, AuditTrail audit )
    {
        ServiceDefinitionDTO dto = null;

        try
        {
            List<Object[]> results = repository.retrieveISOAdapterServiceDetails( serviceName, operationName,version);
            if( results != null && results.size()>0) 
            {
                Object[] result = results.get( 0 );
                dto = new ServiceDefinitionDTO();
                dto.setServiceName( serviceName );
                dto.setAppOperationName( operationName );
                dto.setVersion( version );
                dto.setServiceType( ServiceType.JSON2ISO);
                dto.setServiceID( result[0] != null ? (String) result[0] : null );
                dto.setOperationID( result[1] != null ? (String) result[1] : null );
                dto.setBackendSystem(  result[2] != null ? ((SystemType) result[2]).value() : null  );
                dto.setManualMapping( result[3] != null ? (Boolean) result[3] : null );
                dto.setSourceRequestFileName( result[4] != null ? (String) result[4] : null );
                dto.setDestinationRequestFileName( result[5] != null ? (String) result[5] : null );
                dto.setSourceResponseFileName( result[6] != null ? (String) result[6] : null );
                dto.setDestinationResponseFileName(result[7] != null ? (String) result[7] : null );
                dto.setSourceRequestFileData( result[8] != null ? (String) result[8] : null );
                dto.setSourceResponseFileData( result[9] != null ? (String) result[9] : null );
                dto.setDestinationRequestFileData( result[10] != null ? (String) result[10] : null );
                dto.setDestinationResponseFileData(  result[11] != null ? (String) result[11] : null );
                dto.setReqMapping( result[12] != null ? (String) result[12] : null );
                dto.setResMapping( result[13] != null ? (String) result[13] : null );
                dto.setIsoPortNo( result[14] != null ? (String) result[14] : null );
                dto.setIsoHostName(result[15] != null ? (String) result[15] : null );
                dto.setIsoChannelName( result[16] != null ? (String) result[16] : null );
                dto.setIsoOperationType(result[17] != null ? (String) result[17] : null );
            }
        }
        catch ( Exception e )
        {
        	e.printStackTrace();
            logger.error( "Unable to get services due to :: ", e );
        }
        return dto;
    }
	public Map<String, String> findAllStaticProperties()
	{
		Map<String, String> staticPropertyMap = new HashMap<>();
		try {

			List<Object[]> results = staticPropertyRepository.fetchPropertyDetails();
			Iterator itr = results.iterator();
			while (itr.hasNext()) {

				Object result[] = (Object[]) itr.next();
				staticPropertyMap.put((result[0] != null ? (String) result[0] : null), (result[1] != null ? (String) result[1] : null));

			}
		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}
		return staticPropertyMap;
	}

	private String getProxyStatus(String prePostSetdata, String type) {

		JSONParser jsonParser = new JSONParser();
		String resp = "N";
		try {

			if (StringUtils.isNoneBlank(prePostSetdata, type)) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);
				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							resp = "Y";
						}
					}
				}
			}
		} catch (ParseException e) {
			resp = "N";
		}
		return resp;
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