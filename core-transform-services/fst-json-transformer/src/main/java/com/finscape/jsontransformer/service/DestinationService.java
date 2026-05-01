package com.finscape.jsontransformer.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.Base64;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import org.apache.commons.lang3.StringUtils;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import com.google.gson.JsonObject;
import com.finscape.jsontransformer.security.SSLCertificateValidationNew;
import com.finscape.jsontransformer.util.HMACEncryption;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.HTTPMethod;

import lombok.extern.log4j.Log4j2;

@Service
@Log4j2
public class DestinationService
{
	
    @Autowired
    private RestTemplate restTemplate;
    
	@Autowired
	private HMACEncryption hmacEncryption;

	public ResponseEntity<String> execute(JsonObject payload, ServiceDefinitionDTO service, String expectedType,
			AuditTrail audit, JsonObject fullPayload) throws Exception {
        ResponseEntity<String> response = null;
        long start = System.nanoTime();
        if (service !=null ) {
            audit.setUrl( service.getRequestUrl() );
            if (service.getTokenHeaders() == null || service.getRequestHeaders() == null
        		|| "{}".equals(service.getTokenHeaders())
        		|| "{}".equals(service.getRequestHeaders()) ) {
            	log.info("Missing Headers");

            	String accessToken = "";
        		if( service.getAuthorizationType() != null  && service.getAuthorizationType().length()>0 ) {
        			accessToken = getAccessToken(service, expectedType, fullPayload, payload);
        		}
        		if (payload.get("accessToken")!=null && payload.get("accessToken").toString() != null) {
					accessToken = payload.get("accessToken").toString();
				} 
                response = process(accessToken, service, payload, expectedType, fullPayload, audit);
                
            } else {
                String accessToken = getAccessToken(service, expectedType, fullPayload, payload);
                if (accessToken != null) {
                    return process(accessToken, service, payload, expectedType, fullPayload, audit);
                } else {
                    response = new ResponseEntity<>("{\"status\": \"failure\", \"message\": \"Could not get access token \"}", HttpStatus.UNAUTHORIZED);
                }
            }
        }

        long end = System.nanoTime();
        long serviceTime = TimeUnit.NANOSECONDS.toMillis( end - start );
        audit.setServiceTime( serviceTime );

        log.info( "Execution  took = {} ms", serviceTime );
        
        return response;
    }

    @SuppressWarnings( "unchecked" )
    private String getAccessToken(ServiceDefinitionDTO service, String expectedType, JsonObject payloadMaina, JsonObject payload) throws Exception {
        String accessToken = null;
        String authType = service.getAuthorizationType();
        String encodedString = Base64.getEncoder().encodeToString( (service.getUserName() + ":" + service.getPassword()).getBytes());
		log.info("authType -- " + authType);

        JSONParser jsonParser = new JSONParser();
        
        JSONObject payloadMain = (JSONObject) jsonParser.parse(payloadMaina.toString());
        
		if( "ApiKey".equalsIgnoreCase( authType )) {
        	return "";
        }
        else if( "Basic".equalsIgnoreCase( authType )) {
            return encodedString;
        } else if( "Bearer".equalsIgnoreCase( authType )) {
        
            HttpHeaders headers = new HttpHeaders();
            headers.setAccept(Arrays.asList(MediaType.APPLICATION_JSON));
            JSONObject reqHeaders = (JSONObject) jsonParser.parse(service.getTokenHeaders());
            for (Object hKey : reqHeaders.keySet()) {
                headers.set(hKey.toString(), reqHeaders.get(hKey).toString());
            }
    
            try {
                headers.set("Authorization", "Basic " + encodedString );
                HttpEntity<String> request = new HttpEntity<String>(headers);
                ResponseEntity<String> response = executeRequest(service.getTokenUrl(), HttpMethod.POST, request, expectedType, service,"");
                accessToken = ((JSONObject) jsonParser.parse((String) response.getBody())).get("access_token").toString();
            } catch (Exception e) {
                log.error(e.getMessage());
            }
		} else if ("Bearer_Predefined_Token".equalsIgnoreCase(authType)) {

			try {
				if (StringUtils.isNotBlank(service.getOauthToken())) {
					accessToken = service.getOauthToken();
				}
			} catch (Exception e) {
				log.error(e.getMessage());
			}

		} else if ("Bearer_Body".equalsIgnoreCase(authType)) {
			try {

				if (payloadMain.get("access_token") != null && payloadMain.get("access_token").toString().length() > 0) {
					accessToken = payloadMain.get("access_token").toString();
				} else if (payloadMain.get("token") != null && payloadMain.get("token").toString().length() > 0) {
					accessToken = payloadMain.get("token").toString();
				} else if (StringUtils.isNotBlank(service.getOauthToken())) {
					log.info("Token already exists in database");
					accessToken = service.getOauthToken();
				} else {
					HttpHeaders headers = new HttpHeaders();
					headers.set("Content-Type", "application/json");
					JsonObject payloadToken = new JsonObject();
					getBearerBody(service.getPrePostSetdata(), "oAuthToken_Body_Fields", payloadToken, payloadMain);
					getBearerHeaders(service.getPrePostSetdata(), "oAuthToken_Header_Fields", headers, payloadMain);
					HttpEntity<String> request = new HttpEntity<>(payloadToken.toString(), headers);
					//log.info("getTokenUrl-- {}, getHttpMethod -- {} " , service.getTokenUrl(), service.getHttpMethod() );
					//log.info("request {} " , request);
					ResponseEntity<String> res = null;
					if (service.getPrePostSetdata().contains("oAuthToken_Htttp_Method")) {
						String tokeHttpMethod = getTokeHttpMethod(service.getPrePostSetdata(), "oAuthToken_Htttp_Method");
						res = executeRequest(service.getTokenUrl(), getHttpMethod(tokeHttpMethod), request,	expectedType, service, payloadToken.toString());
					} else {
						res = executeRequest(service.getTokenUrl(), getHttpMethod("POST"), request, expectedType, service, payloadToken.toString());
					}						
						
					log.info("response -- {}", res);
					JSONObject tokenSuccessResponse = new JSONObject();
					if (res.getBody() != null && !res.getBody().isEmpty()) {
						try {
							String responseBody = res.getBody();

							if (responseBody != null && responseBody.toString().length()>0 ) {
								tokenSuccessResponse = (JSONObject) jsonParser.parse(responseBody);
								
								if(tokenSuccessResponse.get("success") !=null && tokenSuccessResponse.get("success").toString().length() >0 ) {
									String successObject = tokenSuccessResponse.get("success").toString();

									if (successObject != null && successObject.contains("token")) {
										JSONObject tokenResponse = (JSONObject) jsonParser.parse(successObject);
										accessToken = tokenResponse.get("token").toString();
									}
									if (successObject != null && successObject.contains("access_token")) {
										JSONObject tokenResponse = (JSONObject) jsonParser.parse(successObject);
										accessToken = tokenResponse.get("access_token").toString();
									}
									if (successObject != null && successObject.contains("accessToken")) {
										JSONObject tokenResponse = (JSONObject) jsonParser.parse(successObject);
										accessToken = tokenResponse.get("accessToken").toString();
									}
								}
								if(tokenSuccessResponse.get("token") !=null && tokenSuccessResponse.get("token").toString().length() >0 ) {
									accessToken = tokenSuccessResponse.get("token").toString();
								}
								if(tokenSuccessResponse.get("access_token") !=null && tokenSuccessResponse.get("access_token").toString().length() >0 ) {
									accessToken = tokenSuccessResponse.get("access_token").toString();
								}
								if(tokenSuccessResponse.get("accessToken") !=null && tokenSuccessResponse.get("accessToken").toString().length() >0 ) {
									accessToken = tokenSuccessResponse.get("accessToken").toString();
								}
								if(tokenSuccessResponse.get("responseBody") !=null && tokenSuccessResponse.get("responseBody").toString().length() >0 ) {
									accessToken = tokenSuccessResponse.get("responseBody").toString();
								}
								if(tokenSuccessResponse.get("result") !=null && tokenSuccessResponse.get("result").toString().length() >0 ) {
									JSONObject result = (JSONObject) tokenSuccessResponse.get("result");
									
									if (result != null && result.get("jwt") != null) {
										accessToken = result.get("jwt").toString();
									}
								}
							}

							log.info("authType -- {} ---accessToken {}", authType, accessToken);

							//if (StringUtils.isNotBlank(accessToken)) {
								//serviceDefinitionRepository.updateTokenById(service.getId(), accessToken);
							//}
						} catch (Exception e) {
							e.printStackTrace();
						}
					}
					setTokenAPIFieldsInRequestBody(service.getPrePostSetdata(), "Set_TokenAPI_Fields_In_RequestBody", tokenSuccessResponse, payload);
				}
			} catch (Exception e) {
				e.printStackTrace();
				log.error(e.getMessage());
			}
		}
        return accessToken;
    }

	private String getTokeHttpMethod(String prePostSetdata, String type) {
		JSONParser jsonParser = new JSONParser();
		String httpMethod = "";
		try {
			JSONArray prePostJsonArray = (JSONArray) jsonParser.parse(prePostSetdata);

			for (Object info : prePostJsonArray) {
				JSONObject json = (JSONObject) info;
				if (json.containsValue(type)) {
					httpMethod = json.get("fieldName").toString().toUpperCase();
					return httpMethod;
				}
			}
		} catch (ParseException e) {
			e.printStackTrace();
		}
		return httpMethod;
	}

	@SuppressWarnings("unchecked")
	private ResponseEntity<String> process(String accessToken, ServiceDefinitionDTO jsonServiceDefinition,
			JsonObject payload, String expectedType, JsonObject fullPayload, AuditTrail audit) throws Exception {
		ResponseEntity<String> response = null;

		log.info("accessToken -- " + accessToken + "---payload ---" + payload);

		HTTPMethod httpMethod = HTTPMethod.valueOf(jsonServiceDefinition.getHttpMethod());
		switch (httpMethod) {
		case POST:
			response = processPost(jsonServiceDefinition, accessToken, payload, expectedType, fullPayload, audit);
			break;
		case GET:
			response = processGet(jsonServiceDefinition, accessToken, payload, expectedType, fullPayload, audit);
			break;
		case DELETE:
			response = processPost(jsonServiceDefinition, accessToken, payload, expectedType, fullPayload, audit);
			break;
		case OPTIONS:
			break;
		case PUT:
			response = processPost(jsonServiceDefinition, accessToken, payload, expectedType, fullPayload, audit);
			break;
		default:
			break;
		}
		return response;
	}

    @SuppressWarnings("unchecked")
    private ResponseEntity<String> processGet(ServiceDefinitionDTO jsonServiceDefinition, String accessToken,
    		JsonObject payload, String expectedType, JsonObject fullPayloadMain, AuditTrail audit) {
    	
        JSONParser jsonParser = new JSONParser();
        String reqUrl = jsonServiceDefinition.getRequestUrl();
        HttpEntity<String> request =null;
        try {
            JSONObject fullPayload  =  (JSONObject) jsonParser.parse(fullPayloadMain.toString()); 

            HttpHeaders headers = getUpdatedPostHeaders(jsonServiceDefinition, accessToken, payload, fullPayloadMain);

            if(jsonServiceDefinition.getContentType()!=null && jsonServiceDefinition.getContentType().length()>0 ) {
      	        headers.set("Content-Type", jsonServiceDefinition.getContentType());
            }
            request = new HttpEntity<String>(payload.toString(), headers);
			if (jsonServiceDefinition.getPrePostSetdata() != null && jsonServiceDefinition.getPrePostSetdata().length() > 0
					&& jsonServiceDefinition.getPrePostSetdata().contains("SEND_EMPTY_REQUESTBODY")) {
				request = new HttpEntity<>("", headers);
				log.info("PrePostSetdata contains SEND_EMPTY_REQUESTBODY so request will be empty : ", request);
				audit.setDestinationRequest("");
				log.info("destionationRequest before API call -- ", request.toString());
			}
            JSONObject pathParams = new JSONObject(); 
            JSONObject queryParams = new JSONObject();

            if(jsonServiceDefinition.getQueryParams()!=null && jsonServiceDefinition.getQueryParams().length()>0) {
                queryParams = (JSONObject) jsonParser.parse(jsonServiceDefinition.getQueryParams());
            }
            if(jsonServiceDefinition.getPathParams()!=null && jsonServiceDefinition.getPathParams().length()>0) {
                pathParams = (JSONObject) jsonParser.parse(jsonServiceDefinition.getPathParams());
            }
            
			if (reqUrl.contains("{") && reqUrl.contains("}") && pathParams != null && pathParams.keySet().size() > 0) {
				for (Object key : pathParams.keySet()) {
					if(jsonServiceDefinition.getDestinationRequestFileName() != null && jsonServiceDefinition.getDestinationRequestFileName().length()>0) {
						if (jsonServiceDefinition.getPrePostSetdata() != null && jsonServiceDefinition.getPrePostSetdata().length() > 0 
            					&& jsonServiceDefinition.getPrePostSetdata().contains("USE_URLENCODER")) {
							reqUrl = reqUrl.replace('{' + key.toString() + '}', URLEncoder.encode(payload.get(key.toString()).getAsString(), "UTF-8"));
            			} else {
							reqUrl = reqUrl.replace('{' + key.toString() + '}', payload.get(key.toString()).getAsString());
            			}
					} else {
						if (jsonServiceDefinition.getPrePostSetdata() != null && jsonServiceDefinition.getPrePostSetdata().length() > 0 
            					&& jsonServiceDefinition.getPrePostSetdata().contains("USE_URLENCODER")) {
							reqUrl = reqUrl.replace('{' + key.toString() + '}', URLEncoder.encode(fullPayload.get(key.toString()).toString(), "UTF-8"));
             			} else {
    						reqUrl = reqUrl.replace('{' + key.toString() + '}', fullPayload.get(key.toString()).toString());
             			}
					}
				}
			}
            if (queryParams != null && queryParams.keySet().size() > 0) {
                
                    if (!reqUrl.endsWith("?")) {
                        reqUrl = reqUrl + '?';
                    }
                    String qParams = "";
                    for (Object key : queryParams.keySet()) {
    					if ("text/html".equals(jsonServiceDefinition.getContentType())) {
                            qParams = qParams + key.toString() + '=' + URLEncoder.encode(payload.get(key.toString()).toString(), "UTF-8") + '&';
    					} else {
    						if(jsonServiceDefinition.getDestinationRequestFileName() != null && jsonServiceDefinition.getDestinationRequestFileName().length()>0) {
    							if (jsonServiceDefinition.getPrePostSetdata() != null && jsonServiceDefinition.getPrePostSetdata().length() > 0 
    	            					&& jsonServiceDefinition.getPrePostSetdata().contains("USE_URLENCODER")) {
        							qParams = qParams + key.toString() + '=' + URLEncoder.encode(payload.get(key.toString()).getAsString(), "UTF-8") + '&';
    	             			} else {
        							qParams = qParams + key.toString() + '=' + payload.get(key.toString()).getAsString() + '&';
    	             			}
    						} else {
    							if (jsonServiceDefinition.getPrePostSetdata() != null && jsonServiceDefinition.getPrePostSetdata().length() > 0 
    	            					&& jsonServiceDefinition.getPrePostSetdata().contains("USE_URLENCODER")) {
        							qParams = qParams + key.toString() + '=' + URLEncoder.encode(fullPayload.get(key.toString()).toString(), "UTF-8") + '&';
    	             			} else {
        							qParams = qParams + key.toString() + '=' + fullPayload.get(key.toString()).toString() + '&';
    	             			}
    						}
    					}
                    }
                    qParams = qParams.substring(0, qParams.length() - 1);
                    reqUrl = reqUrl + qParams;
                    
                    audit.setUrl(reqUrl);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return executeRequest (reqUrl, getHttpMethod(jsonServiceDefinition.getHttpMethod().toString()), request, expectedType, jsonServiceDefinition, payload.toString() );
    }

    @SuppressWarnings("unchecked")
    private ResponseEntity<String> processPost( ServiceDefinitionDTO jsonServiceDefinition, String accessToken,
    		JsonObject payload, String expectedType, JsonObject fullPayloadMain, AuditTrail audit) throws ParseException {
        HttpHeaders headers = new HttpHeaders();
        ResponseEntity<String> res =null;
        JSONParser jsonParser = new JSONParser();
        JSONObject fullPayload  =  (JSONObject) jsonParser.parse(fullPayloadMain.toString()); 
    	String reqUrl = jsonServiceDefinition.getRequestUrl();
        try {
        	
        	if(accessToken!=null && accessToken.length()>0) {
                headers = getUpdatedPostHeaders(jsonServiceDefinition, accessToken, payload, fullPayloadMain);
        	} else {
                headers = getUpdatedPostHeadersNoToken(jsonServiceDefinition, payload, fullPayloadMain);
        	}

            JSONObject pathParams = new JSONObject(); 
            JSONObject queryParams = new JSONObject();

            if(jsonServiceDefinition.getQueryParams()!=null && jsonServiceDefinition.getQueryParams().length()>0) {
                queryParams = (JSONObject) jsonParser.parse(jsonServiceDefinition.getQueryParams());
            }
            if(jsonServiceDefinition.getPathParams()!=null && jsonServiceDefinition.getPathParams().length()>0) {
                pathParams = (JSONObject) jsonParser.parse(jsonServiceDefinition.getPathParams());
            }
            
            if (reqUrl.contains("{") && reqUrl.contains("}") && pathParams != null && pathParams.keySet().size() > 0) {
                for (Object key : pathParams.keySet()) {
                	if(jsonServiceDefinition.getDestinationRequestFileName() != null && jsonServiceDefinition.getDestinationRequestFileName().length()>0) {
            			if (jsonServiceDefinition.getPrePostSetdata() != null && jsonServiceDefinition.getPrePostSetdata().length() > 0 
            					&& jsonServiceDefinition.getPrePostSetdata().contains("USE_URLENCODER")) {
                    		reqUrl = reqUrl.replace('{' + key.toString() + '}', URLEncoder.encode(payload.get(key.toString()).getAsString(), "UTF-8"));
            			} else {
                    		reqUrl = reqUrl.replace('{' + key.toString() + '}', payload.get(key.toString()).getAsString());
            			}
					} else {
						if (jsonServiceDefinition.getPrePostSetdata() != null && jsonServiceDefinition.getPrePostSetdata().length() > 0 
            					&& jsonServiceDefinition.getPrePostSetdata().contains("USE_URLENCODER")) {
		                    reqUrl = reqUrl.replace('{' + key.toString() + '}', URLEncoder.encode(fullPayload.get(key.toString()).toString(), "UTF-8"));
            			} else {
    	                    reqUrl = reqUrl.replace('{' + key.toString() + '}', fullPayload.get(key.toString()).toString());
            			}
					}
                }
            } 
            if (queryParams != null && queryParams.keySet().size() > 0) {
                
                    if (!reqUrl.endsWith("?")) {
                        reqUrl = reqUrl + '?';
                    }
                    String qParams = "";
                    for (Object key : queryParams.keySet()) {
                    	if(jsonServiceDefinition.getDestinationRequestFileName() != null && jsonServiceDefinition.getDestinationRequestFileName().length()>0) {
                    		if (jsonServiceDefinition.getPrePostSetdata() != null && jsonServiceDefinition.getPrePostSetdata().length() > 0 
                					&& jsonServiceDefinition.getPrePostSetdata().contains("USE_URLENCODER")) {
                        		qParams = qParams + key.toString() + '=' + URLEncoder.encode(payload.get(key.toString()).getAsString(), "UTF-8") + '&';
                			} else {
                        		qParams = qParams + key.toString() + '=' + payload.get(key.toString()).getAsString() + '&';
                			}
						} else {
							if (jsonServiceDefinition.getPrePostSetdata() != null && jsonServiceDefinition.getPrePostSetdata().length() > 0 
                					&& jsonServiceDefinition.getPrePostSetdata().contains("USE_URLENCODER")) {
		                        qParams = qParams + key.toString() + '=' + URLEncoder.encode(fullPayload.get(key.toString()).toString(), "UTF-8") + '&';
                			} else {
    	                        qParams = qParams + key.toString() + '=' + fullPayload.get(key.toString()).toString() + '&';
                			}
						}
                    }
                    qParams = qParams.substring(0, qParams.length() - 1);
                    reqUrl = reqUrl + qParams;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    	
        boolean formUrlEncodedFieldsAvailable=false;
    	if (jsonServiceDefinition.getFormUrlEncodedFields() != null && (!"{}".equals(jsonServiceDefinition.getFormUrlEncodedFields()))) {
			headers.set("Content-Type", "application/x-www-form-urlencoded");

			MultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();

			JSONObject reqHeaders = (JSONObject) jsonParser.parse(jsonServiceDefinition.getFormUrlEncodedFields());
			for (Object hKey : reqHeaders.keySet()) {
	    		formUrlEncodedFieldsAvailable  = true;
				headers.set(hKey.toString(), reqHeaders.get(hKey).toString());
				map.add(hKey.toString(), reqHeaders.get(hKey).toString());
			}
			log.info("map -- {}", map);

			HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<MultiValueMap<String, String>>(map, headers);
			log.info("request -- {}", request);
			res = executeRequest1(jsonServiceDefinition.getRequestUrl(), getHttpMethod(jsonServiceDefinition.getHttpMethod().toString()), request, expectedType, jsonServiceDefinition);
		} 
    	if(!formUrlEncodedFieldsAvailable){
	        headers.set("Content-Type", "application/json");
	        HttpEntity<String> request = new HttpEntity<>(payload.toString(), headers);

			if (jsonServiceDefinition.getPrePostSetdata() != null && jsonServiceDefinition.getPrePostSetdata().length() > 0 && jsonServiceDefinition.getPrePostSetdata().contains("SEND_EMPTY_REQUESTBODY")) {
				request = new HttpEntity<>("", headers);
				log.info("PrePostSetdata contains SEND_EMPTY_REQUESTBODY so request will be empty : ", request);
				audit.setDestinationRequest("");
				log.info("destionationRequest before API call -- ", request.toString());
			}
			res = executeRequest(reqUrl, getHttpMethod(jsonServiceDefinition.getHttpMethod().toString()), request, expectedType, jsonServiceDefinition, payload.toString());
    	}
       return res;
    }
    
    @SuppressWarnings("unchecked")
	private HttpHeaders getUpdatedPostHeaders(ServiceDefinitionDTO jsonServiceDefinition, String accessToken,
			JsonObject payloadhh, JsonObject fullPayloadMain) {
        HttpHeaders headers = new HttpHeaders();
        JSONParser jsonParser = new JSONParser();
        try {
        	
			JSONObject fullPayload = (JSONObject) jsonParser.parse(fullPayloadMain.toString());

			if (jsonServiceDefinition.getRequestHeaders()!=null && jsonServiceDefinition.getRequestHeaders().length()>0) {
                JSONObject reqHeaders = (JSONObject) jsonParser.parse(jsonServiceDefinition.getRequestHeaders());
                long epoch = System.currentTimeMillis()/1000;

                reqHeaders.keySet().forEach(key -> {
            		String headerValue=reqHeaders.get(key).toString();

                    if (key.toString().contentEquals("X-Reference-Id")) {
                        String referrenceId = fullPayload.get("externalId").toString(); // UUID.randomUUID().toString();
                        headers.set(key.toString(), referrenceId);
                    } else {
                    	if(jsonServiceDefinition.getInpuRequestHeaders()!=null && 
                    			jsonServiceDefinition.getInpuRequestHeaders().size()>0 && 
                    			jsonServiceDefinition.getInpuRequestHeaders().get(key) !=null ) {
                        	headers.set(key.toString(), jsonServiceDefinition.getInpuRequestHeaders().get(key));
                    	} else if(fullPayload.get(key) !=null && fullPayload.get(key).toString().length()>0) {
                            headers.set(key.toString(), fullPayload.get(key).toString());
                    	} else {
                            headers.set(key.toString(), reqHeaders.get(key).toString());
                    	}

						if ("Timestamp.RequestBody".equalsIgnoreCase(headerValue)) {
							String encryptionKey = getEncryptionKey(jsonServiceDefinition.getPrePostSetdata(), "REQUEST", key.toString());
							String encryptionType = getEncryptionType(jsonServiceDefinition.getPrePostSetdata(), "REQUEST", key.toString());
							
							if("HmacSHA256".equals(encryptionType)) {
								headers.set(key.toString(), hmacEncryption.hmacEncryptionWithHex(String.valueOf(epoch) + "." + fullPayload.toString(), encryptionKey));
							}
						}
						if ("Timestamp".equalsIgnoreCase(headerValue)) {
                            headers.set(key.toString(), String.valueOf(epoch) );
						}
                    }
                });
        	}
        	
            String authType = jsonServiceDefinition.getAuthorizationType();
            if(  "Bearer".equalsIgnoreCase( authType )) {
                headers.set("Authorization", "Bearer " + accessToken);
                if (jsonServiceDefinition.getPrePostSetdata() != null && 
    				jsonServiceDefinition.getPrePostSetdata().length() > 0 && 
    				jsonServiceDefinition.getPrePostSetdata().contains("Exclude_Bearer_Token_In_Authorization")) {
                	headers.set("Authorization", accessToken);
        		}
            } else if( "Bearer_Body".equalsIgnoreCase( authType )) {
                headers.set("Authorization", "Bearer " + accessToken);
				if (jsonServiceDefinition.getPrePostSetdata() != null && 
					jsonServiceDefinition.getPrePostSetdata().length() > 0 && 
					jsonServiceDefinition.getPrePostSetdata().contains("Exclude_Bearer_Token_In_Authorization")) {
					headers.set("Authorization", accessToken);
    			}
			} else if ("Bearer_Predefined_Token".equalsIgnoreCase(authType)) {

				try {
					if (StringUtils.isNotBlank(jsonServiceDefinition.getOauthToken())) {
						accessToken = jsonServiceDefinition.getOauthToken();
					}
				} catch (Exception e) {
					log.error(e.getMessage());
				}

			} else if( "Basic".equalsIgnoreCase( authType )) {
                headers.set("Authorization", "Basic " + accessToken);
            } else if("ApiKey".equalsIgnoreCase( authType )) {
            	String tokenHeaders = jsonServiceDefinition.getTokenHeaders();
            	if( tokenHeaders != null && !tokenHeaders.isEmpty() ) {
            		if( tokenHeaders.contains(":")) {
            			JSONObject headerData = (JSONObject) jsonParser.parse( tokenHeaders );
            			if( headerData != null ) {
            				Set<String> keySet = headerData.keySet();
            				for( String key: keySet ) {
            					headers.add(key, headerData.get(key).toString());
            				}
            			}
            		}
            		else {
            			log.info("Invalid token headers : {}", jsonServiceDefinition.getApiName() );
            		}
            	}
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return headers;
    }

    @SuppressWarnings("unchecked")
	private HttpHeaders getUpdatedPostHeadersNoToken(ServiceDefinitionDTO jsonServiceDefinition, JsonObject payload1,
			JsonObject fullPayloadMain) {
        HttpHeaders headers = new HttpHeaders();
        JSONParser jsonParser = new JSONParser();
        try {
        	
       	   JSONObject payload  = (JSONObject) jsonParser.parse(fullPayloadMain.toString());
       	 
        	if(jsonServiceDefinition.getRequestHeaders()!=null && jsonServiceDefinition.getRequestHeaders().length()>0) {
                JSONObject reqHeaders = (JSONObject) jsonParser.parse(jsonServiceDefinition.getRequestHeaders());
                
                long epoch = System.currentTimeMillis()/1000;

                reqHeaders.keySet().forEach(key -> {
            		String headerValue=reqHeaders.get(key).toString();
                    if (key.toString().contentEquals("X-Reference-Id")) {
                        String referrenceId = payload.get("externalId").toString(); // UUID.randomUUID().toString();
                        headers.set(key.toString(), referrenceId);
                    } else {
                    	if(jsonServiceDefinition.getInpuRequestHeaders()!=null && 
                    			jsonServiceDefinition.getInpuRequestHeaders().size()>0 && 
                    			jsonServiceDefinition.getInpuRequestHeaders().get(key) !=null ) {
                        	headers.set(key.toString(), jsonServiceDefinition.getInpuRequestHeaders().get(key));
                    	} else if(payload.get(key) !=null && payload.get(key).toString().length()>0) {
                            headers.set(key.toString(), payload.get(key).toString());
                    	} else {
                            headers.set(key.toString(), reqHeaders.get(key).toString());
                    	}

						if ("Timestamp.RequestBody".equalsIgnoreCase(headerValue)) {
							String encryptionKey = getEncryptionKey(jsonServiceDefinition.getPrePostSetdata(), "REQUEST", key.toString());
							String encryptionType = getEncryptionType(jsonServiceDefinition.getPrePostSetdata(), "REQUEST", key.toString());
							
							if("HmacSHA256".equals(encryptionType)) {
								headers.set(key.toString(), hmacEncryption.hmacEncryptionWithHex(String.valueOf(epoch) + "." + payload.toString(), encryptionKey));
							}
						}
						if ("Timestamp".equalsIgnoreCase(headerValue)) {
                            headers.set(key.toString(), String.valueOf(epoch) );
						}
                    }
                });
        	}
        } catch (Exception e) {
            e.printStackTrace();
        }
        return headers;
    }
    
	private ResponseEntity<String> executeRequest(String requestUrl, HttpMethod method, HttpEntity<String> request,
			String expectedType, ServiceDefinitionDTO serviceDefinitionDTO, String req) {
    	
    	if("Service_With_https".equalsIgnoreCase(serviceDefinitionDTO.getBackendSystem()) ) {
    		log.info("backendSystem == "+serviceDefinitionDTO.getBackendSystem());
    	} else {
        	//SSLCertificateValidation.disable();
        	SSLCertificateValidationNew.disable();
    	}
		log.info("ServiceUrl -- {} --- Method {}, Request is {}", requestUrl, method, request.toString());
    	if( expectedType != null && expectedType.equalsIgnoreCase("byteArray") )
    	{
    		ResponseEntity<byte[]> response = restTemplate.exchange(requestUrl, method, request, byte[].class );
			String res = Base64.getEncoder().encodeToString( response.getBody() );
			return new ResponseEntity<>( res, response.getHeaders(), response.getStatusCode() );
    	}
    	else
		{
			if ("Y".equalsIgnoreCase(serviceDefinitionDTO.getProxyEnabledStatus()) ) {
				RestTemplate restTemplate1 = new RestTemplate();
				SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
				Proxy proxy1 = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(serviceDefinitionDTO.getProxyIP(), serviceDefinitionDTO.getProxyPort()));
				factory.setProxy(proxy1);
				factory.setReadTimeout(5000000);
				factory.setConnectTimeout(5000000);
				restTemplate1.setRequestFactory(factory);
				return restTemplate1.exchange(requestUrl, method, request, String.class);
			} else {
	    		if ("text/html".equals(serviceDefinitionDTO.getContentType())) {
	
	    			ResponseEntity<String> resp = null;
					StringBuffer response = new StringBuffer();
	
					try {
						URL obj = new URL(requestUrl);
						HttpURLConnection con;
						con = (HttpURLConnection) obj.openConnection();
	
						int responseCode = con.getResponseCode();
						System.out.println("\nSending 'GET' request to URL : " + requestUrl);
						System.out.println("Response Code : " + responseCode);
	
						BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()));
						String inputLine;
	
						while ((inputLine = in.readLine()) != null) {
							response.append(inputLine);
						}
						in.close();
						System.out.println("Response is : " + response);
						HttpHeaders headers = new HttpHeaders();
						headers.set("Content-Type", "application/json");
						resp =  new ResponseEntity<String> (response.toString(), headers, HttpStatus.valueOf(responseCode));
					} catch (IOException e) {
						e.printStackTrace();
					}
					return resp;
				}else {
	    			return restTemplate.exchange(requestUrl, method, request, String.class);
	    		}
			}
		}
    }

	private ResponseEntity<String> executeRequest1(String requestUrl, HttpMethod method,
			HttpEntity<MultiValueMap<String, String>> request, String expectedType,
			ServiceDefinitionDTO serviceDefinitionDTO) {
    	
    	if("Service_With_https".equalsIgnoreCase(serviceDefinitionDTO.getBackendSystem()) ) {
    		log.info("backendSystem == "+serviceDefinitionDTO.getBackendSystem());
    	} else {
    		SSLCertificateValidationNew.disable();
    	}
    	log.info("requestUrl -- "+requestUrl+" and method is--- "+method);
    	log.info("request -- "+request);
    	
    	return restTemplate.exchange(requestUrl, method, request, String.class);
    	
    }
    
    private HttpMethod getHttpMethod(String method) {
        switch (method.toUpperCase()) {
        case "GET":
            return HttpMethod.GET;
        case "POST":
            return HttpMethod.POST;
        case "PUT":
            return HttpMethod.PUT;
        case "DELETE":
            return HttpMethod.DELETE;
        case "OPTIONS":
            return HttpMethod.OPTIONS;
        default:
            return HttpMethod.GET;
        }
    }

	private String getEncryptionKey(String prePostSetdata, String type, String fieldNameRequest) {

		String resp = "";
		try {
			JSONParser jsonParser = new JSONParser();
			if (StringUtils.isNoneBlank(prePostSetdata, fieldNameRequest, type)) {
				JSONArray prePostjson;

				prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							// log.info("Found mapping data for type {} in prePostSetdata", type);
							String fieldName = json.get("fieldName").toString();
							String encryptionkey = "";
							if (json.containsKey("value")) {
								encryptionkey = json.get("value").toString();
							}
							if (fieldNameRequest.equalsIgnoreCase(fieldName)) {
								resp = encryptionkey;
							}

						}
					}
				}
			}
		} catch (ParseException e) {
			resp = "";
		}
		return resp;
	}

	private String getEncryptionType(String prePostSetdata, String type, String fieldNameRequest) {

		JSONParser jsonParser = new JSONParser();
		String resp = "";
		try {

			if (StringUtils.isNoneBlank(prePostSetdata, fieldNameRequest, type)) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);
				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							// log.info("Found mapping data for type {} in prePostSetdata", type);
							String fieldName = json.get("fieldName").toString();
							String encryptionType = "";
							if (json.containsKey("encryptionType")) {
								encryptionType = json.get("encryptionType").toString();
							}

							if (fieldNameRequest.equalsIgnoreCase(fieldName)) {
								resp = encryptionType;
							}

						}
					}
				}
				// log.info(" payload is {}", payload);
			}
		} catch (ParseException e) {
			resp = "";
		}
		return resp;
	}
	
	private void getBearerBody(String prePostSetdata, String type, JsonObject payloadToken, JSONObject payloadMain) {

		JSONParser jsonParser = new JSONParser();
		try {
			if (StringUtils.isNoneBlank(prePostSetdata, type)) {
				JSONArray prePostjsonObject = (JSONArray) jsonParser.parse(prePostSetdata);
				if (prePostjsonObject != null) {

					for (Object info : prePostjsonObject) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							String fieldName = json.get("fieldName").toString();
							String value ="";
							if(json.get("value") !=null && json.get("value").toString().length()>0) {
								value = json.get("value").toString();
							}
							payloadToken.addProperty(fieldName, "");

							if (value != null && value.length()>0 ) {
								payloadToken.addProperty(fieldName, value);
							}
							
							if (payloadMain != null && payloadMain.get(fieldName.trim()) != null) {
								payloadToken.addProperty(fieldName, payloadMain.get(fieldName.trim()).toString());
							}

						}
					}
				}
			}
		} catch (ParseException e) {
		}
	}

	private void setTokenAPIFieldsInRequestBody(String prePostSetdata, String type, JSONObject tokenAPIResponse, JsonObject payloadMain) {
		JSONParser jsonParser = new JSONParser();
		try {
			if (StringUtils.isNoneBlank(prePostSetdata, type)) {
				JSONArray prePostjsonObject = (JSONArray) jsonParser.parse(prePostSetdata);
				if (prePostjsonObject != null) {
					for (Object info : prePostjsonObject) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							String fieldName = json.get("fieldName").toString();
							if(tokenAPIResponse.get(fieldName) !=null && tokenAPIResponse.get(fieldName).toString().length()>0) {
								payloadMain.addProperty( fieldName, tokenAPIResponse.get(fieldName).toString());
							}
						}
					}
				}
			}
		} catch (ParseException e) {
		}
	}
	private void getBearerHeaders(String prePostSetdata, String type, HttpHeaders headers, JSONObject payloadMain) {

		JSONParser jsonParser = new JSONParser();
		try {
			if (StringUtils.isNoneBlank(prePostSetdata, type)) {
				JSONArray prePostjsonObject = (JSONArray) jsonParser.parse(prePostSetdata);
				if (prePostjsonObject != null) {

					for (Object info : prePostjsonObject) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							String fieldName = json.get("fieldName").toString();
							String value ="";
							if(json.get("value") !=null && json.get("value").toString().length()>0) {
								value = json.get("value").toString();
							}
							if (payloadMain != null && payloadMain.get(fieldName.trim()) != null) {
								headers.add(fieldName, payloadMain.get(fieldName.trim()).toString());
							} else if (value != null && value.length()>0 ) {
								headers.add(fieldName, value);
							} else {
								headers.add( fieldName, "");
							}
						}
					}
				}
			}
		} catch (ParseException e) {
		}
	}
	
	
}
