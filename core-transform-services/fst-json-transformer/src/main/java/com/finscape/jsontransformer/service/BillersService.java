package com.finscape.jsontransformer.service;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;
import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;
import jakarta.xml.soap.SOAPPart;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.TransformerFactoryConfigurationError;
import javax.xml.transform.dom.DOMResult;
import javax.xml.transform.sax.SAXSource;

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
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.Text;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.JsonObject;
import com.finscape.jsontransformer.util.CommonUtil;
import com.finscape.commonlib.dto.BillerMaintenanceDTO;
import com.finscape.commonlib.dto.TransferTypeDTO;
import com.finscape.commonlib.model.AuditTrail;
import com.finscape.commonlib.model.ServiceType;
import com.finscape.commonlib.repository.BasicAuthUsersRepository;
import com.finscape.commonlib.repository.BillerMaintenanceRepository;
import com.finscape.commonlib.repository.TransferTypeRepository;

@Service("billerService")
public class BillersService  {

	static Logger logger = LoggerFactory.getLogger(BillersService.class);

	@Autowired
	private BillerMaintenanceRepository repository;
	
	@Autowired
	private TransferTypeRepository paymentRepository;

	@Autowired
	private CommonUtil commonUtil;
	
	@Autowired
	private APIManagerService apiManagerService;

	@Autowired
	private BasicAuthUsersRepository usersRepository;
	
	@Value("${json2jsonBaseUrl}")
	private String json2jsonBaseUrl;

	@Value("${json2xmlBaseUrl}")
	private String json2xmlBaseUrl;

	@Value("${dbAdapterBaseUrl}")
	private String dbAdapterBaseUrl;

	@Value("${orchestraBaseUrl}")
	private String orchestraBaseUrl;

	@Autowired
	private RestTemplate restTemplate;

	@Value("${templateFilePath}")
	private String templateFilePath;
	
	public ResponseEntity<Object> validateStudentNumbers(String studentNo, JSONObject mainRequest,
			BillerMaintenanceDTO billerDTO, AuditTrail audit, String formatType) {
		logger.info("in validateStudentNumbers method ");

		ObjectMapper oMapper = new ObjectMapper();

		oMapper.configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES, true);

		logger.info("mainRequest is  {} ", mainRequest);
		StringBuilder mainResp= new StringBuilder();
		HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", "text/xml");
		try {
			mainResp= new StringBuilder();
			mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
			mainResp.append("<soap:Body>");
			mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
			mainResp.append("<SubmitTransactionResult><![CDATA[<BILL_VALIDATION>");
			mainResp.append("<STATUS>");
			mainResp.append("<VALID>N</VALID>");
			mainResp.append("<DESC>Account is invalid</DESC>");
			mainResp.append("</STATUS>");
			mainResp.append("<FIELD_VALUE>"+studentNo+"</FIELD_VALUE>");
			mainResp.append("<FIELD_DESCRIPTION></FIELD_DESCRIPTION>");
			mainResp.append("</BILL_VALIDATION>]]></SubmitTransactionResult>");
			mainResp.append("</SubmitTransactionResponse>");
			mainResp.append("</soap:Body>");
			mainResp.append("</soap:Envelope>");
			
			String studentNameField = getStudentFieldName(billerDTO.getBillerMoreDetails(), "Student_Name_Field");
			JSONParser jsonParser = new JSONParser();

			HttpHeaders headersreq = new HttpHeaders();
			headersreq.set("Content-Type", "application/json");
			HttpEntity<String> request = new HttpEntity<>(mainRequest.toString(), headersreq);
			audit.setDestinationRequest(mainRequest.toString());
			audit.setDestinationRequestDate( new Date());
			audit.setUrl(billerDTO.getApiManagerUrl());
			logger.info("getApiManagerUrl ==== {}, Request {} ", billerDTO.getApiManagerUrl(), request);
 			ResponseEntity<String> respObj = restTemplate.exchange(billerDTO.getApiManagerUrl(), HttpMethod.POST, request, String.class);
			String studentValidation="FAIL";
			String studentName="";
			JSONObject resBody = new JSONObject();

			if (respObj != null && respObj.getBody() != null && !respObj.getBody().isEmpty()) {
				audit.setDestinationResponse(respObj.getBody().toString());
				audit.setDestinationResponseDate(new Date());
				
				if(ServiceType.JSON2DB.equals(billerDTO.getServiceType())) {
					
					JSONObject dbRespObjList1 = (JSONObject) jsonParser.parse(respObj.getBody());

					if(dbRespObjList1.get("response") !=null) {
						JSONArray dbRespObjList = (JSONArray) (dbRespObjList1.get("response"));
						for (Object dbRespObj : dbRespObjList) {
							resBody = (JSONObject) dbRespObj;
							studentValidation="SUCCESS";
						}
					}
					
				} else {
					resBody = (JSONObject) jsonParser.parse(respObj.getBody());
				}

			}
			logger.info("resBody ==== " + resBody);

			if (resBody != null) {
				if (resBody.get("processStatus") !=null ) {
					studentValidation = resBody.get("processStatus").toString();
				}
				if (resBody.get("memberName") !=null ) {
					studentName = resBody.get("memberName").toString();
				}
				if (resBody.get(studentNameField) !=null ) {
					studentName = resBody.get(studentNameField).toString();
				}
			}         
			if("SUCCESS".equals(studentValidation)) {
				mainResp= new StringBuilder();
				mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
				mainResp.append("<soap:Body>");
				mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
				mainResp.append("<SubmitTransactionResult><![CDATA[<BILL_VALIDATION>");
				mainResp.append("<STATUS>");
				mainResp.append("<VALID>Y</VALID>");
				mainResp.append("<DESC>Account is valid</DESC>");
				mainResp.append("</STATUS>");
				mainResp.append("<FIELD_VALUE>"+studentNo+"</FIELD_VALUE>");
				mainResp.append("<FIELD_DESCRIPTION>"+studentName+"</FIELD_DESCRIPTION>");
				mainResp.append("</BILL_VALIDATION>]]></SubmitTransactionResult>");
				mainResp.append("</SubmitTransactionResponse>");
				mainResp.append("</soap:Body>");
				mainResp.append("</soap:Envelope>");
				audit.setSourceResponse(mainResp.toString());
				audit.setSourceResponseDate(new Date());
				
				if("json".equals(formatType)) {
					headers.set("Content-Type", "application/json");
					JsonObject mainRespjson = commonUtil.convertPayloadAsJSONObject(mainResp.toString());
					return new ResponseEntity<>(mainRespjson.toString(), headers, HttpStatus.OK);
				} else {
					return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.OK);
				}
			}

		}  catch (Exception e) {
			e.printStackTrace();
			logger.error("Failed to execute with service = {}, operation = {}. Reason - {}", billerDTO.getValidationServiceName(), billerDTO.getValidationOperationName(), e.getMessage());
			audit.setSourceResponse(mainResp.toString());
			audit.setSourceResponseDate(new Date());
			
			if("json".equals(formatType)) {
				headers.set("Content-Type", "application/json");
				JsonObject mainRespjson = commonUtil.convertPayloadAsJSONObject(mainResp.toString());
				return new ResponseEntity<>(mainRespjson.toString(), headers,HttpStatus.INTERNAL_SERVER_ERROR);
			} else {
				return new ResponseEntity<>(mainResp.toString(), headers,HttpStatus.INTERNAL_SERVER_ERROR);
			}
			
		}

		return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.INTERNAL_SERVER_ERROR);
	}

	public BillerMaintenanceDTO prepareBillersDataObject(String studentNo, String billerName, String transactionType) {

		BillerMaintenanceDTO billerDTO = null;
		try {

			List<Object[]> results = repository.retrieveBillerDetails(billerName, transactionType);
			Iterator itr = results.iterator();
			while (itr.hasNext()) {
				billerDTO = new BillerMaintenanceDTO();
				Object result[] = (Object[]) itr.next();
				billerDTO.setId(result[0] != null ? ( Long ) result[0] : null);
				billerDTO.setBillerName(result[1] != null ? (String) result[1] : null);
				billerDTO.setBillerDesc(result[2] != null ? (String) result[2] : null);
				billerDTO.setBillerMoreDetails( result[3] != null ? (String) result[3] : null);
				billerDTO.setValidationOperationId(result[4] != null ? (String) result[4] : null);
				billerDTO.setValidationServiceId(result[5] != null ? (String) result[5] : null);
				billerDTO.setServiceType(result[6] != null ? (ServiceType) result[6] : null);
				billerDTO.setValidationServiceName(result[7] != null ? (String) result[7] : null);
				billerDTO.setValidationServiceVersion(result[8] != null ? (Double) result[8] : null);
				billerDTO.setValidationOperationName(result[9] != null ? (String) result[9] : null);
				
				if(billerDTO.getServiceType().equals(ServiceType.JSON2JSON )) {
					billerDTO.setApiManagerUrl(json2jsonBaseUrl+"/"+billerDTO.getValidationServiceName()+"/"+billerDTO.getValidationOperationName()+"/"+billerDTO.getValidationServiceVersion());
				}
				if(billerDTO.getServiceType().equals(ServiceType.JSON2XML )) {
					billerDTO.setApiManagerUrl(json2xmlBaseUrl+"/"+billerDTO.getValidationServiceName()+"/"+billerDTO.getValidationOperationName()+"/"+billerDTO.getValidationServiceVersion());
				}
				if(billerDTO.getServiceType().equals(ServiceType.JSON2DB )) {
					billerDTO.setApiManagerUrl(dbAdapterBaseUrl+"/"+billerDTO.getValidationServiceName()+"/"+billerDTO.getValidationOperationName()+"/"+billerDTO.getValidationServiceVersion());
				}
				if(billerDTO.getServiceType().equals(ServiceType.ORCHESTRATION )) {
					billerDTO.setApiManagerUrl(orchestraBaseUrl+"/"+billerDTO.getValidationServiceName()+"/"+billerDTO.getValidationOperationName()+"/"+billerDTO.getValidationServiceVersion());
				}
				
			}

		} catch (Exception e) {
			e.printStackTrace();
			logger.error("Unable to get services due to :: ", e);
		}
		return billerDTO;
	}

	private String getStudentFieldName(String prePostSetdata, String type) {
		String studentNameField = "";
		
		try {
			JSONParser jsonParser = new JSONParser();
			logger.info(" processBusinessLogic is {} payload is {}", prePostSetdata, type);
			if (StringUtils.isNoneBlank(prePostSetdata, type )) {
				JSONArray prePostjson;

				prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						String fieldName = "";

						if(json.get("fieldName") !=null && json.get("fieldName").toString().length()>0 ) {
							fieldName = json.get("fieldName").toString();
						}
						String reqRespType = json.get("reqRespType").toString();
						
						// Below if condition is to find out the field name
						if (reqRespType.equalsIgnoreCase(type)) {
							studentNameField=fieldName;
						}						
					}
				}
			}
			
		} catch (ParseException e) {
			e.printStackTrace();
		}
		return studentNameField;
	}

	public ResponseEntity<Object> billerPayment(String temRequestXml, AuditTrail audit, JSONObject payload,
			TransferTypeDTO transferTypeDTO, String formatType) {
		logger.info("in billerPayment method ");

		StringBuilder mainResp = new StringBuilder();
		String ftResp = "";
		HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", "text/xml");

		try {
			
			String apiManagerUrl = "";
			mainResp = new StringBuilder();
			mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
			mainResp.append("<soap:Body>");
			mainResp.append("<SubmitTransactionResponse>");
			
			if(transferTypeDTO.getCdataFlag()!=null && "Y".equals(transferTypeDTO.getCdataFlag()) )  {
				mainResp.append("<SubmitTransactionResult><![CDATA[Please enter valid data]]></SubmitTransactionResult>");
			} else {
				mainResp.append("<SubmitTransactionResult>Please enter valid data</SubmitTransactionResult>");
			}
			mainResp.append("</SubmitTransactionResponse>");
			mainResp.append("</soap:Body>");
			mainResp.append("</soap:Envelope>");
			
			String additionalFields="";
			if (transferTypeDTO !=null && transferTypeDTO.getUrl()!= null && transferTypeDTO.getUrl().length() > 0) {
				apiManagerUrl = transferTypeDTO.getUrl();
				additionalFields=transferTypeDTO.getAdditionalFields();

				if(transferTypeDTO.getAdditionalFields()!=null && "[]".equals(transferTypeDTO.getAdditionalFields() ) ) {
					additionalFields = "";
				} 
				
			} else {
				if("json".equals(formatType)) {
					headers.set("Content-Type", "application/json");
					JsonObject mainRespjson = commonUtil.convertPayloadAsJSONObject(mainResp.toString());
					return new ResponseEntity<>(mainRespjson.toString(), headers, HttpStatus.INTERNAL_SERVER_ERROR);
				} else {
					return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.INTERNAL_SERVER_ERROR);
				}
				
			}

			if (transferTypeDTO.getUri() != null && transferTypeDTO.getUri().length() > 0 && transferTypeDTO.getUri2() != null && transferTypeDTO.getUri2().length() > 0) {
				try {
	
					MessageFactory messageFactory = MessageFactory.newInstance();
					SOAPMessage soapMessage = messageFactory.createMessage();
					SOAPPart soapPart = soapMessage.getSOAPPart();
	
					// SOAP Envelope
					SOAPEnvelope soapEnvelope = soapPart.getEnvelope();
					soapEnvelope.setPrefix(transferTypeDTO.getPrefix());
					soapEnvelope.addNamespaceDeclaration(transferTypeDTO.getPrefix2(), transferTypeDTO.getUri2());
					soapMessage.getSOAPHeader().setPrefix(transferTypeDTO.getPrefix());
	
					// SOAP Body
					SOAPBody soapBody = soapEnvelope.getBody();
					soapBody.setPrefix(transferTypeDTO.getPrefix());
	
					Document xmlDoc = convertString(temRequestXml);
					if ("Y".equals(transferTypeDTO.getPrefixFlagRequired())) {
						SOAPElement firstChild = soapBody.addChildElement(xmlDoc.getFirstChild().getLocalName(), transferTypeDTO.getPrefixValue());
						convertToReq(xmlDoc.getFirstChild(), firstChild, transferTypeDTO.getPrefixValue());
					}else {
						soapBody.addDocument(xmlDoc);
					}
					ByteArrayOutputStream baos = new ByteArrayOutputStream();
					soapMessage.writeTo(baos);
					temRequestXml = new String(baos.toByteArray());
				} catch (Exception e) {
					e.printStackTrace();
				}
			} else if(additionalFields!=null && additionalFields.length()>0) {
				temRequestXml = fieldMappingTransation(additionalFields, "field_mapping", payload);
			}
			
			System.out.println("Converted Request == "+temRequestXml);
			HttpHeaders headersreq = new HttpHeaders();
			HttpEntity<String> request = new HttpEntity<>(temRequestXml, headersreq);
			audit.setDestinationRequest(temRequestXml);
			audit.setDestinationRequestDate( new Date());
			audit.setUrl(apiManagerUrl);
			logger.info("getApiManagerUrl ==== {}, Request {} ", apiManagerUrl, request);
 			ResponseEntity<String> respObj = restTemplate.exchange(apiManagerUrl, HttpMethod.POST, request, String.class);
			logger.info("respObj.getBody() ==  ", respObj.getBody());

			if (respObj != null && respObj.getBody() != null) {
				ftResp = respObj.getBody().replace("\n", "");
			}
			logger.info("resBody ==== " + ftResp);
			mainResp = new StringBuilder();
			mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
			mainResp.append("<soap:Body>");
			mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
			if(transferTypeDTO.getCdataFlag()!=null && "Y".equals(transferTypeDTO.getCdataFlag()) )  {
				mainResp.append("<SubmitTransactionResult><![CDATA["+ftResp+"]]></SubmitTransactionResult>");
			} else {
				mainResp.append("<SubmitTransactionResult>"+ftResp+"</SubmitTransactionResult>");
			}
			mainResp.append("</SubmitTransactionResponse>");
			mainResp.append("</soap:Body>");
			mainResp.append("</soap:Envelope>");
			audit.setDestinationResponse(respObj.getBody().toString());
			audit.setDestinationResponseDate(new Date());
			
			if("json".equals(formatType)) {
				headers.set("Content-Type", "application/json");
				JsonObject mainRespjson = commonUtil.convertPayloadAsJSONObject(mainResp.toString());
				return new ResponseEntity<>(mainRespjson.toString(), headers, HttpStatus.OK);
			} else {
				return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.OK);
			}
			
		} catch (HttpStatusCodeException ex) {
			ex.printStackTrace();
			mainResp = new StringBuilder();
			mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
			mainResp.append("<soap:Body>");
			mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
			if(transferTypeDTO.getCdataFlag()!=null && "Y".equals(transferTypeDTO.getCdataFlag()) )  {
				mainResp.append("<SubmitTransactionResult><![CDATA["+ex.getResponseBodyAsString()+"]]></SubmitTransactionResult>");
			} else {
				mainResp.append("<SubmitTransactionResult>"+ex.getResponseBodyAsString()+"</SubmitTransactionResult>");
			}
			mainResp.append("</SubmitTransactionResponse>");
			mainResp.append("</soap:Body>");
			mainResp.append("</soap:Envelope>");
			int statusCode = ex.getRawStatusCode();
			audit.setDestinationResponse(mainResp.toString());
			audit.setDestinationResponseDate(new Date());
			if("json".equals(formatType)) {
				headers.set("Content-Type", "application/json");
				JsonObject mainRespjson = commonUtil.convertPayloadAsJSONObject(mainResp.toString());
				return new ResponseEntity<>(mainRespjson.toString(), headers, HttpStatus.valueOf(ex.getRawStatusCode()));
			} else {
				return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.valueOf(ex.getRawStatusCode()));
			}
		}  catch (RestClientResponseException re) {
			mainResp = new StringBuilder();
			mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
			mainResp.append("<soap:Body>");
			mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
			if(transferTypeDTO.getCdataFlag()!=null && "Y".equals(transferTypeDTO.getCdataFlag()) )  {
				mainResp.append("<SubmitTransactionResult><![CDATA["+re.getResponseBodyAsString()+"]]></SubmitTransactionResult>");
			} else {
				mainResp.append("<SubmitTransactionResult>"+re.getResponseBodyAsString()+"</SubmitTransactionResult>");
			}
			mainResp.append("</SubmitTransactionResponse>");
			mainResp.append("</soap:Body>");
			mainResp.append("</soap:Envelope>");
			audit.setDestinationResponse(mainResp.toString());
			audit.setDestinationResponseDate(new Date());
			if("json".equals(formatType)) {
				headers.set("Content-Type", "application/json");
				JsonObject mainRespjson = commonUtil.convertPayloadAsJSONObject(mainResp.toString());
				return new ResponseEntity<>(mainRespjson.toString(), headers, HttpStatus.valueOf(re.getRawStatusCode()));	
			} else {
				return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.valueOf(re.getRawStatusCode()));	
			}
		} catch (Exception e) {
			mainResp = new StringBuilder();
			mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
			mainResp.append("<soap:Body>");
			mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
			if(transferTypeDTO.getCdataFlag()!=null && "Y".equals(transferTypeDTO.getCdataFlag()) )  {
				mainResp.append("<SubmitTransactionResult><![CDATA["+e.getMessage()+"]]></SubmitTransactionResult>");
			} else {
				mainResp.append("<SubmitTransactionResult>"+e.getMessage()+"</SubmitTransactionResult>");
			}
			mainResp.append("</SubmitTransactionResponse>");
			mainResp.append("</soap:Body>");
			mainResp.append("</soap:Envelope>");
			audit.setDestinationResponse(mainResp.toString());
			audit.setDestinationResponseDate(new Date());
			if("json".equals(formatType)) {
				headers.set("Content-Type", "application/json");
				JsonObject mainRespjson = commonUtil.convertPayloadAsJSONObject(mainResp.toString());
				return new ResponseEntity<>(mainRespjson.toString(), headers, HttpStatus.INTERNAL_SERVER_ERROR);			
			} else {
				return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.INTERNAL_SERVER_ERROR);			
			}
		}
	}

	private static void convertToReq(Node dom, SOAPElement ele, String prefix) {
		try {
			if (dom.hasChildNodes()) {
				NodeList nodeList = dom.getChildNodes();
				for (int i = 0; i < nodeList.getLength(); i++) {
					Node x = nodeList.item(i);
					if (x.hasChildNodes()) {
						SOAPElement sNode = ele.addChildElement(x.getLocalName(), prefix);
						if (x.getChildNodes().getLength() == 1 && x.getFirstChild() instanceof Text) {
							sNode.setNodeValue(x.getNodeValue());
							sNode.setTextContent(x.getTextContent());
						} else if (x.getChildNodes().getLength() >= 1) {
							convertToReq(x, sNode, prefix);
						}
					} else {
						if (!(x instanceof Text)) {
							SOAPElement sNode = ele.addChildElement(x.getLocalName(), prefix);
							if (x.getChildNodes().getLength() == 1 && x.getFirstChild() instanceof Text) {
								sNode.setNodeValue(x.getNodeValue());
								sNode.setTextContent(x.getTextContent());
							}
						}
					}
				}
			}
		} catch (DOMException e) {
			e.printStackTrace();
		} catch (SOAPException e) {
			e.printStackTrace();
		}
	}

	private static Document convertString(String xmlStr) {
		try {
			SAXParserFactory spf = SAXParserFactory.newInstance();
			spf.setNamespaceAware(true);
			final SAXParser saxParser = spf.newSAXParser();
			final SAXSource saxSource = new SAXSource(saxParser.getXMLReader(),
					new InputSource(new StringReader(xmlStr)));

			final Transformer transformer = TransformerFactory.newInstance().newTransformer();
			final Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
			final DOMResult result = new DOMResult(document);
			transformer.transform(saxSource, result);
			return (Document) result.getNode();
		} catch (TransformerConfigurationException e) {
			e.printStackTrace();
		} catch (ParserConfigurationException e) {
			e.printStackTrace();
		} catch (SAXException e) {
			e.printStackTrace();
		} catch (TransformerFactoryConfigurationError e) {
			e.printStackTrace();
		} catch (TransformerException e) {
			e.printStackTrace();
		}
		return null;
	}
	
	public String fieldMappingTransation(String prePostSetdata, String type, JSONObject payload) {
		JSONObject request = new JSONObject();
		try {
			JSONParser jsonParser = new JSONParser();
			if (StringUtils.isNoneBlank(prePostSetdata, type.toString())) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						String reqRespType = json.get("reqRespType").toString();
						if (reqRespType.equals(type)) {

							if (json.get("fieldName") != null && json.get("fieldName").toString().length() > 0) {
								String fieldName = json.get("fieldName").toString();
								String fieldDestinationFieldName = "";
								if (json.get("value") != null && json.get("value").toString().length() > 0) {
									fieldDestinationFieldName = json.get("value").toString();
								}
								String fieldvalue = getFieldValue(fieldName, payload);
								request.put(fieldDestinationFieldName, fieldvalue.trim());
							}
						}
					}
				}
			}

		} catch (ParseException e) {
		}
		return request.toJSONString();
	}
	public String getFieldValue(String fieldName, JSONObject payload) {
		String fieldValue = "";
		try {
			for (Object key1 : payload.keySet()) {
				 
				String keyStr1 = (String) key1;
				Object keyValue1 = payload.get(keyStr1);
				
				if (keyValue1 instanceof JSONObject) {
					JSONObject payload2 = (JSONObject) payload.get(keyStr1);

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
													if (fieldName.equals(keyStr5)) {
														fieldValue = payload5.get(keyStr5).toString();
													}  
												} 
											}
										} else {
											if (fieldName.equals(keyStr4)) {
												fieldValue = payload4.get(keyStr4).toString();
											}  
										} 
									}
								} else {

									if (fieldName.equals(keyStr3)) {
										fieldValue = payload3.get(keyStr3).toString();
									}  
								} 
							}
						} else {
							if (fieldName.equals(keyStr2)) {
								fieldValue = payload2.get(keyStr2).toString();
							}  
						} 
					}
				} else {
					 
					if (fieldName.equals(keyStr1)) {
						fieldValue = payload.get(keyStr1).toString();
					}  
				} 
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return fieldValue;
	}
	
	public String fieldMappingBillers (String prePostSetdata, String type, JSONObject payload) {
		JSONObject request = payload;
		try {
			JSONParser jsonParser = new JSONParser();
			if (StringUtils.isNoneBlank(prePostSetdata, type.toString())) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						String reqRespType = json.get("reqRespType").toString();
						if (reqRespType.equals(type)) {

							if (json.get("fieldName") != null && json.get("fieldName").toString().length() > 0) {
								String fieldName = json.get("fieldName").toString();
								String fieldDestinationFieldName = "";
								if (json.get("value") != null && json.get("value").toString().length() > 0) {
									fieldDestinationFieldName = json.get("value").toString();
								}
								String fieldvalue = getFieldValue(fieldName, payload);
								request.put(fieldDestinationFieldName, fieldvalue.trim());
							}
						}
					}
				}
			}

		} catch (ParseException e) {
		}
		return request.toJSONString();
	}
	
	
	public void getAdditionalParams(String prePostSetdata, String type, JSONObject payload) {
		try {
			JSONParser jsonParser = new JSONParser();
			if (StringUtils.isNoneBlank(prePostSetdata, type.toString())) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						String reqRespType = json.get("reqRespType").toString();
						if (reqRespType.equals(type)) {

							if (json.get("fieldName") != null && json.get("fieldName").toString().length() > 0) {
								String fieldName = json.get("fieldName").toString();
								String fieldDestinationFieldName = "";
								if (json.get("value") != null && json.get("value").toString().length() > 0) {
									fieldDestinationFieldName = json.get("value").toString();
								}
								payload.put(fieldName, fieldDestinationFieldName.trim());
							}
						}
					}
				}
			}

		} catch (ParseException e) {
			e.printStackTrace();
		}
	}
	
	public TransferTypeDTO prepareTransferTypeDataObject(String transactionType) {

		TransferTypeDTO transferTypeDTO = null;
		try {

			List<Object[]> results = paymentRepository.retrieveTransferTypeDetails(transactionType);
			Iterator itr = results.iterator();
			while (itr.hasNext()) {
				transferTypeDTO = new TransferTypeDTO();
				Object result[] = (Object[]) itr.next();
				transferTypeDTO.setId(result[0] != null ? ( Integer ) result[0] : null);
				transferTypeDTO.setTransactionType(result[1] != null ? (String) result[1] : null);
				transferTypeDTO.setTransactionTypeDesc(result[2] != null ? (String) result[2] : null);
				transferTypeDTO.setUri( result[3] != null ? (String) result[3] : null);
				transferTypeDTO.setPrefix(result[4] != null ? (String) result[4] : null);
				transferTypeDTO.setUri2(result[5] != null ? (String) result[5] : null);
				transferTypeDTO.setPrefix2(result[6] != null ? (String) result[6] : null);
				//transferTypeDTO.setUrl( result[7] != null ? (String) result[7] : null);
				transferTypeDTO.setPrefixFlagRequired( result[7] != null ? (String) result[7] : null);
				transferTypeDTO.setPrefixValue( result[8] != null ? (String) result[8] : null);
				transferTypeDTO.setAdditionalFields( result[9] != null ? (String) result[9] : null);
				transferTypeDTO.setServiceType(result[10] != null ? (ServiceType) result[10] : null);
				transferTypeDTO.setServiceName( result[11] != null ? (String) result[11] : null);
				transferTypeDTO.setVersionNo(result[12] != null ? (Double) result[12] : null);
				transferTypeDTO.setOperationName( result[13] != null ? (String) result[13] : null);
				transferTypeDTO.setCdataFlag( result[14] != null ? (String) result[14] : null);
				
				if(transferTypeDTO.getServiceType().equals(ServiceType.JSON2JSON )) {
					transferTypeDTO.setUrl(json2jsonBaseUrl+"/"+transferTypeDTO.getServiceName()+"/"+transferTypeDTO.getOperationName()+"/"+transferTypeDTO.getVersionNo());
				}
				if(transferTypeDTO.getServiceType().equals(ServiceType.JSON2XML )) {
					transferTypeDTO.setUrl(json2xmlBaseUrl+"/"+transferTypeDTO.getServiceName()+"/"+transferTypeDTO.getOperationName()+"/"+transferTypeDTO.getVersionNo());
				}
				if(transferTypeDTO.getServiceType().equals(ServiceType.JSON2DB )) {
					transferTypeDTO.setUrl(dbAdapterBaseUrl+"/"+transferTypeDTO.getServiceName()+"/"+transferTypeDTO.getOperationName()+"/"+transferTypeDTO.getVersionNo());
				}
				if(transferTypeDTO.getServiceType().equals(ServiceType.ORCHESTRATION )) {
					transferTypeDTO.setUrl(orchestraBaseUrl+"/"+transferTypeDTO.getServiceName()+"/"+transferTypeDTO.getOperationName()+"/"+transferTypeDTO.getVersionNo());
				}
			}

		} catch (Exception e) {
			e.printStackTrace();
			logger.error("Unable to get services due to :: ", e);
		}
		return transferTypeDTO;
	}

	public void retrieveBillerServiceDetails(String serviceName, String operationName, Double version, AuditTrail audit) {
		try {
			List<Object[]> results = repository.retrieveBillerServiceDetails(serviceName, operationName, version);
			if (results != null && results.size() > 0) {
				Object[] result = results.get(0);
				audit.setServiceID(result[0] != null ? (String) result[0] : null);
				audit.setOperationID(result[1] != null ? (String) result[1] : null);
				audit.setServiceName(serviceName);
				audit.setOperationName(operationName);
			}
		} catch (Exception e) {
			logger.error("Unable to get services due to :: ", e);
		}
	}
	
	public ResponseEntity<Object> processCBZAPI(String payloadXML, AuditTrail audit, String userName, String password) {
		logger.info("in processCBZAPI method ");

		HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", "text/xml");
		StringBuilder mainResp = new StringBuilder();

		try {
			String apiManagerUrl = "";
	        Map<String, String> staticPropertyMap = apiManagerService.findAllStaticProperties();

	        if (staticPropertyMap.get("CBZESB_API_URL") != null) {
	        	apiManagerUrl = staticPropertyMap.get("CBZESB_API_URL") ;
			}
	        
			if (staticPropertyMap.get("CBZESB_API_DR_ENABLED") != null && ("Y".equalsIgnoreCase(staticPropertyMap.get("CBZESB_API_DR_ENABLED")) || "Yes".equalsIgnoreCase(staticPropertyMap.get("CBZESB_API_DR_ENABLED")))) {
				if (staticPropertyMap.get("CBZESB_API_DR_URL") != null) {
					apiManagerUrl = staticPropertyMap.get("CBZESB_API_DR_URL");
				}
			}
			audit.setDestinationRequest(commonUtil.maskData( payloadXML));
			audit.setDestinationRequestDate(new Date());
			audit.setUrl(apiManagerUrl);
			ResponseEntity<Object> response = callService(apiManagerUrl, payloadXML, userName, password);
			audit.setDestinationResponse(response.getBody().toString());
			audit.setDestinationResponseDate(new Date());
			return response;
		} catch (HttpStatusCodeException ex) {
			ex.printStackTrace();
			mainResp = new StringBuilder();
			mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
			mainResp.append("<soap:Body>");
			mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
			mainResp.append("<SubmitTransactionResult><![CDATA["+ex.getResponseBodyAsString()+"]]></SubmitTransactionResult>");
			mainResp.append("</SubmitTransactionResponse>");
			mainResp.append("</soap:Body>");
			mainResp.append("</soap:Envelope>");
			audit.setDestinationResponse(mainResp.toString());
			audit.setDestinationResponseDate(new Date());
			return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.valueOf(ex.getRawStatusCode()));
		}  catch (RestClientResponseException re) {
			mainResp = new StringBuilder();
			mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
			mainResp.append("<soap:Body>");
			mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
			mainResp.append("<SubmitTransactionResult><![CDATA["+re.getResponseBodyAsString()+"]]></SubmitTransactionResult>");
			mainResp.append("</SubmitTransactionResponse>");
			mainResp.append("</soap:Body>");
			mainResp.append("</soap:Envelope>");
			audit.setDestinationResponse(mainResp.toString());
			audit.setDestinationResponseDate(new Date());
			return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.valueOf(re.getRawStatusCode()));	
		} catch (Exception e) {
			mainResp = new StringBuilder();
			mainResp.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
			mainResp.append("<soap:Body>");
			mainResp.append("<SubmitTransactionResponse xmlns=\"http://tempuri.org/\">");
			mainResp.append("<SubmitTransactionResult><![CDATA["+e.getMessage()+"]]></SubmitTransactionResult>");
			mainResp.append("</SubmitTransactionResponse>");
			mainResp.append("</soap:Body>");
			mainResp.append("</soap:Envelope>");
			audit.setDestinationResponse(mainResp.toString());
			audit.setDestinationResponseDate(new Date());
			return new ResponseEntity<>(mainResp.toString(), headers, HttpStatus.INTERNAL_SERVER_ERROR);			
		}
	}

	public ResponseEntity<Object> callService(String serviceUrl, String transformedString, String userName, String password ) throws Exception {
		logger.info("in callHttpURLConnection------------------");
		ResponseEntity<Object> responseEntity = null;
		
		String responseString = "";
		String outputString = "";
		BufferedReader in=null;
		URL url = new URL(serviceUrl);
        logger.info("ServiceUrl = {}, Method = {}, " , serviceUrl);
        
		HttpURLConnection con=  (HttpURLConnection) url.openConnection();
		con.setRequestMethod("POST");
		con.setRequestProperty("Content-Type", "text/xml");
		 
		String encoded = Base64.getEncoder().encodeToString((userName+":"+password).getBytes(StandardCharsets.UTF_8));
		con.setRequestProperty("Authorization", "Basic "+encoded);
		
		con.setDoOutput(true);
		DataOutputStream wr = new DataOutputStream(con.getOutputStream());
		wr.writeBytes(transformedString);
		wr.flush();
		wr.close();
		InputStreamReader isr=null;
		
		if (100 <= con.getResponseCode() && con.getResponseCode() <= 399) {
			isr = new InputStreamReader(con.getInputStream(), Charset.forName("UTF-8"));
		} else {
			isr = new InputStreamReader(con.getErrorStream(), Charset.forName("UTF-8"));
		}
		
		logger.info(" ResponseCode == "+con.getResponseCode());
		in = new BufferedReader(isr);

		while ((responseString = in.readLine()) != null) {
			outputString = outputString + responseString;
		}
		in.close();
		logger.info("Response outputString------------------");
		logger.info(outputString);
        HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", "text/xml");
		responseEntity =  new ResponseEntity<Object> (outputString, headers, HttpStatus.valueOf(con.getResponseCode()));
		return responseEntity;
	}

	public boolean validateUserCredentials(String userName, String password) {
		boolean stts = false;
		try {
			List<Object[]> results = usersRepository.findByUsernameAndRawPassword(userName, password);
			Iterator itr = results.iterator();
			if (itr != null && itr.hasNext()) {
				stts = true;
			} else {
				stts = false;
			}
		} catch (Exception e) {
			stts = false;
		}
		return stts;
	}
	
}