package com.finscape.jsontransformer.util;

import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;

import org.apache.commons.lang3.StringUtils;
import org.json.XML;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.spi.json.GsonJsonProvider;

import lombok.extern.log4j.Log4j2;

@Log4j2
@Service
public class CommonUtil {
	
	static Logger logger = LoggerFactory.getLogger(CommonUtil.class);
	private static final com.jayway.jsonpath.Configuration jPathConfiguration = com.jayway.jsonpath.Configuration
			.builder().jsonProvider(new GsonJsonProvider())/* .mappingProvider(new JacksonMappingProvider()) */
			.build();

	public JsonObject convertPayloadAsJSONObject(String payloadTransaction) {
		JsonObject json = new JsonObject();
		try {
			if (payloadTransaction.trim().startsWith("[")) {
				JsonArray jsonArray = new Gson().fromJson(payloadTransaction, JsonArray.class);
				JsonArray modifiedArray = new JsonArray();
				for (JsonElement element : jsonArray) {
					modifiedArray.add(element.getAsJsonObject());
				}
				json.add("bodyDetails", modifiedArray);
				logger.info("After Response: " + modifiedArray);
			} else {
				json = new Gson().fromJson(payloadTransaction, JsonObject.class);
				if (json.has("root")) {
					json = json.getAsJsonObject("root");
				}
			}
		} catch (Exception e) {

			try {
				String jsonString = new Gson().fromJson(payloadTransaction, String.class);
				json = new Gson().fromJson(jsonString, JsonObject.class);
				if(json.has("root")) {
					json = json.getAsJsonObject("root");
				}
			} catch (Exception e2) {

				try {
					org.json.JSONObject responseObject = XML.toJSONObject(payloadTransaction);
					String convertedJson = updateKeys(responseObject.toString());
					json = new Gson().fromJson(convertedJson, JsonObject.class);
					if(json.has("root")) {
						json = json.getAsJsonObject("root");
					}
					System.out.println("XML convertedObject == " + json);
				} catch (Exception e1) {

				}
			}
		}
		return json;
	}

	public String isXMLInput(String payloadTransaction) {
		JsonObject json = new JsonObject();
		String isXMLInputFlag="N";
		try {

			json = new Gson().fromJson(payloadTransaction, JsonObject.class);
			isXMLInputFlag="N";
		} catch (Exception e) {
			try {
				String jsonString = new Gson().fromJson(payloadTransaction, String.class);
				json = new Gson().fromJson(jsonString, JsonObject.class);
				isXMLInputFlag="N";
			} catch (Exception e2) {

				try {
					org.json.JSONObject responseObject = XML.toJSONObject(payloadTransaction);
					String convertedJson = updateKeys(responseObject.toString());
					json = new Gson().fromJson(convertedJson, JsonObject.class);
					System.out.println("XML convertedObject == " + json);
					isXMLInputFlag="Y";
				} catch (Exception e1) {

				}
			}
		}
		return isXMLInputFlag;
	}
	public String updateKeys(String input) throws Exception {
		final String regex = "(\\\"[\\w:\\.-]*\\\":\\s*)";
		final Pattern pattern = Pattern.compile(regex, Pattern.MULTILINE);
		final Matcher matcher = pattern.matcher(input);

		while (matcher.find()) {
			String key = matcher.group(0);
			String modifiedKey = StringUtils.substringBefore(StringUtils.substringAfter(key, "\""), "\":");
			if (modifiedKey.contains(":"))
				modifiedKey = modifiedKey.replace(":", StringUtils.EMPTY);
			if (modifiedKey.contains("-"))
				modifiedKey = modifiedKey.replace("-", "_");
			if (modifiedKey.contains("."))
				modifiedKey = modifiedKey.replace(".", "_");

			input = input.replace(key, "\"" + modifiedKey + "\":");
		}

		return input;
	}
	
	public static String processBusinessLogic(String prePostSetdata, JsonObject payload, int statusCode) {
		String response="";
		try {
			JSONParser jsonParser = new JSONParser();
			logger.info(" Naresh prePostSetdata {} ", prePostSetdata);
			logger.info(" Naresh processBusinessLogicis {} ", payload);
			
			if (StringUtils.isNoneBlank(prePostSetdata, payload.toString())) {
				JSONArray prePostjson;

				prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);

				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						String validationKey = "";
						String actionType = "";
						String fieldName = "";
						String value = "";
						String processType = "";

						if(json.get("value")!=null && json.get("value").toString().length()>0) {
							value = json.get("value").toString();
						}
						if(json.get("fieldName")!=null && json.get("fieldName").toString().length()>0) {
							fieldName = json.get("fieldName").toString();
						}
						if(json.get("validationKey")!=null && json.get("validationKey").toString().length()>0) {
							validationKey = json.get("validationKey").toString();
						}
						if(json.get("actionType")!=null && json.get("actionType").toString().length()>0) {
							actionType = json.get("actionType").toString();
						}
						if(json.get("processType")!=null && json.get("processType").toString().length()>0) {
							processType = json.get("processType").toString();
						}

						System.out.println("validationKey ===  " + validationKey);
						System.out.println("actionType ===   " + actionType);
						System.out.println("fieldName ===   " + fieldName);
						System.out.println("value ===   " + value);
						System.out.println("processType ===   " + processType);

 						if ("Set_Field_Value".equals(processType)) {
 							if("Based On Status Code".equals(actionType)) {
 								if(Integer.parseInt(fieldName) == statusCode ) {
 									response=value;
 	 							}
 							}
 							
						}
					}
				}
			}
			
		} catch (ParseException e) {
			e.printStackTrace();
		}
		return response;
	}
	
	public String maskData(String xmlString) {
		String updatedXmlString = "";
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			DocumentBuilder builder;
			builder = factory.newDocumentBuilder();

			InputSource inputSource = new InputSource(new StringReader(xmlString));
			Document document = builder.parse(inputSource);

			Element rootElement = document.getDocumentElement();
			Element usernameElement = (Element) rootElement.getElementsByTagName("tem:Username").item(0);
			if(usernameElement!=null) {
				usernameElement.setTextContent("*****");
			}
			Element temPasswordElement = (Element) rootElement.getElementsByTagName("tem:Password").item(0);

			if(temPasswordElement!=null) {
				temPasswordElement.setTextContent("*****");
			}
			updatedXmlString = documentToXmlString(document);
		} catch ( Exception e) {
			e.printStackTrace();
		}
		return updatedXmlString;
	}

    private static String documentToXmlString(Document document) throws TransformerException {
        TransformerFactory transformerFactory = TransformerFactory.newInstance();
        Transformer transformer = transformerFactory.newTransformer();
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(document), new StreamResult(writer));
        return writer.toString();
    }
    
    
    public static List<String> getJsonPathsFromJson(String json) {
		List<String> pathList = new ArrayList<>();
		org.json.JSONObject object = new org.json.JSONObject(json);
		String jsonPath = "";
		if (object != org.json.JSONObject.NULL) {
			readObject(object, jsonPath, pathList);
		}
		return pathList;
	}

	public static List<String> getJsonPathsFromXml(String xml) {
		List<String> pathList = new ArrayList<>();
		org.json.JSONObject object = XML.toJSONObject(xml);
		String jsonPath = "";
		if (object != org.json.JSONObject.NULL) {
			readObject(object, jsonPath, pathList);
		}
		return pathList;
	}

	public static void readObject(org.json.JSONObject object, String jsonPath, List<String> pathList) {
		Set keysItrSet = object.keySet();
		String parentPath = jsonPath;
		Iterator<String> keysItr = keysItrSet.iterator();
		while (keysItr.hasNext()) {
			String key = keysItr.next();
			Object value = object.get(key);
			jsonPath = org.springframework.util.StringUtils.hasLength(parentPath) ? (parentPath + "." + key) : key;

			if (value instanceof org.json.JSONObject) {
				readObject((org.json.JSONObject) value, jsonPath, pathList);
			} else if (value instanceof org.json.JSONArray) { // is a value
				readArray((org.json.JSONArray) value, jsonPath, pathList);
			} else { // is a value
				pathList.add(jsonPath);
			}
		}
	}

	public static void readArray(org.json.JSONArray array, String jsonPath, List<String> pathList) {
		String parentPath = jsonPath;
		for (int i = 0; i < array.length(); i++) {
			Object value = array.get(i);
			jsonPath = parentPath + "." + i ;

			if (value instanceof org.json.JSONArray) {
				readArray((org.json.JSONArray) value, jsonPath, pathList);
			} else if (value instanceof org.json.JSONObject) {
				readObject((org.json.JSONObject) value, jsonPath, pathList);
			} else { // is a value
				pathList.add(jsonPath);
			}
		}
	}
	
	public String maskValues(String payload, String mapping) {
		String isXMLInputFlag = isXMLInput(payload);
		if("Y".endsWith(isXMLInputFlag))
			return maskXmlValues(payload, mapping);
		else 
			return maskJsonValues(payload, mapping);
	}

	public String maskJsonValues(String payload, String mapping) {
		try {
			DocumentContext destContext = JsonPath.using(jPathConfiguration).parse(payload);
			org.json.JSONObject payloadObj = new org.json.JSONObject(payload);
			org.json.JSONObject mappingObj = new org.json.JSONObject(mapping);
			List<String> pathList = getJsonPathsFromJson(payloadObj.toString());
			for (String destPathKey : pathList) {
				String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", destPathKey);
				net.minidev.json.JSONArray mappedJson = JsonPath.read(mappingObj.toString(), mappedJsonQuery);
				if (!mappedJson.isEmpty()) {
					replaceJsonNodeValues(mappingObj, destContext, mappedJson);
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return payload;
	}

	private void replaceJsonNodeValues(org.json.JSONObject mappingObj, DocumentContext destContext, net.minidev.json.JSONArray mappedJson) {
		// get the mapped json object
		org.json.JSONObject mappedJsonObj = new org.json.JSONObject(new org.json.JSONArray(mappedJson.toJSONString()).getJSONObject(0).toString());
		Object destPathkey = JsonPath.read(mappedJsonObj.toString(), "$.path");
		Object payloadPathKey = JsonPath.read(mappedJsonObj.toString(), "$.mapping.path");
		try {
			// get the value to be replaced
			Object replaceValue = getMaskedPayloadPathValue(mappingObj, destPathkey.toString());
			destContext.set(
					JsonPath.compile(
							"$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
					replaceValue);
		} catch (Exception e) {
			if (e instanceof PathNotFoundException) {
				log.info(String.format("%1s not found for == %2s", payloadPathKey.toString(), destPathkey));
			}
			e.printStackTrace();
		}
	}

	public String maskXmlValues(String payload, String mapping) {
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			DocumentBuilder builder = factory.newDocumentBuilder();
			Document doc = builder.parse(new ByteArrayInputStream(payload.getBytes()));
			XPathFactory xPathfactory = XPathFactory.newInstance();
			XPath xpath = xPathfactory.newXPath();
			org.json.JSONObject payloadObj = XML.toJSONObject(payload);
			org.json.JSONObject mappingObj = new org.json.JSONObject(mapping);
			List<String> pathList = getJsonPathsFromXml(payload.toString());
			for (String destPathKey : pathList) {
				String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", destPathKey);
				net.minidev.json.JSONArray mappedJson = JsonPath.read(mapping.toString(), mappedJsonQuery);
				if (!mappedJson.isEmpty()) {
					replaceXmlNodeValues(doc, xpath, payloadObj, mappingObj, mappedJson);
				}
			}
			DOMSource domSource = new DOMSource(doc);
			StringWriter writer = new StringWriter();
			StreamResult result = new StreamResult(writer);
			TransformerFactory tf = TransformerFactory.newInstance();
			Transformer transformer = tf.newTransformer();
			transformer.transform(domSource, result);
			return writer.toString();
		} catch (Exception e) {
			e.printStackTrace();
			log.error("Error while masking the xml request");
		}
		return payload;
	}

	private void replaceXmlNodeValues(Document doc, XPath xpath, org.json.JSONObject payloadObj, org.json.JSONObject mappingObj,
			net.minidev.json.JSONArray mappedJson) {
		org.json.JSONObject mappedJsonObj = new org.json.JSONObject(
				new org.json.JSONArray(mappedJson.toJSONString()).getJSONObject(0).toString());
		Object destPathkey = JsonPath.read(mappedJsonObj.toString(), "$.path");
		String path1 = destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]")
				.replaceAll("(\\w+:)(\\w+)", "/*[local-name()='$2']").replaceAll("\\.", "/");
		try {
			NodeList nodes = (NodeList) xpath.evaluate(path1, doc, XPathConstants.NODESET);
			Object replaceValue = getMaskedPayloadPathValue(mappingObj, destPathkey.toString());
			if(Objects.nonNull(replaceValue))
				nodes.item(0).getFirstChild().setNodeValue(replaceValue.toString());
		} catch (Exception e) {
			if (e instanceof PathNotFoundException) {
				try {
					NodeList nodes = (NodeList) xpath.evaluate(path1, doc, XPathConstants.NODESET);
					nodes.item(0).getFirstChild().setNodeValue("");
				} catch (XPathExpressionException | DOMException e1) {
					e1.printStackTrace();
				}
			}
			e.printStackTrace();
		}
	}
	
	private Object getMaskedPayloadPathValue(org.json.JSONObject mappingObj, String replacePath) {
		Object payloadPathValue = null;

		String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", replacePath);
		net.minidev.json.JSONArray mappedJson = JsonPath.read(mappingObj.toString(), mappedJsonQuery);
		try {
			log.info("Obtaining mask value from mapping");
			payloadPathValue = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.mask");
			if (Objects.nonNull(payloadPathValue) && ((boolean)payloadPathValue)) {
				payloadPathValue = "**********";
			}
		} catch (Exception e) {
			e.printStackTrace();
			log.error("Error while masking the request");
		}

		return payloadPathValue;
	}

    
}
