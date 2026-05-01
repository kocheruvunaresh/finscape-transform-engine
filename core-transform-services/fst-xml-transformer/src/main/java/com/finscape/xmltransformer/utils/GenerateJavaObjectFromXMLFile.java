package com.finscape.xmltransformer.utils;

import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;

import org.json.XML;
import org.json.simple.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import com.google.gson.JsonObject;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.spi.json.JsonOrgJsonProvider;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;

import freemarker.ext.beans.BeansWrapperBuilder;
import freemarker.ext.dom.NodeModel;
import freemarker.template.Configuration;
import freemarker.template.TemplateHashModel;
import net.minidev.json.JSONArray;

public class GenerateJavaObjectFromXMLFile {

	static Logger logger = LoggerFactory.getLogger(GenerateJavaObjectFromXMLFile.class);

	private static final com.jayway.jsonpath.Configuration jPathConfiguration = com.jayway.jsonpath.Configuration
			.builder().jsonProvider(new JsonOrgJsonProvider()).build();

	public String process12(String templatepath, String templateName, String fullPayload, JSONObject reqHeaders,
			ServiceDefinitionDTO serviceDefinitionDto) throws Exception {

		String output = "";

		if (serviceDefinitionDto.getManualMapping() != null && serviceDefinitionDto.getManualMapping()) {
			output = serviceDefinitionDto.getDestinationRequestFileData();

			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			DocumentBuilder builder = factory.newDocumentBuilder();
			Document doc = builder.parse(new ByteArrayInputStream(output.getBytes()));
			XPathFactory xPathfactory = XPathFactory.newInstance();
			XPath xpath = xPathfactory.newXPath();

//			replaceDomDataBymapping(doc, xpath, new org.json.JSONObject(fullPayload),
//					new org.json.JSONObject(serviceDefinitionDto.getReqMapping()));
			if (serviceDefinitionDto.getInputFormatType().equalsIgnoreCase("XMLTOXML")) {
				org.json.JSONObject fPayload = XML.toJSONObject(fullPayload);
				fPayload = (fPayload.length() == 1 && fPayload.has("root")) ? fPayload.getJSONObject("root") : fPayload;
				replaceDomDataBymappingV1(doc, xpath, fullPayload,
						new org.json.JSONObject(serviceDefinitionDto.getReqMapping()), output, serviceDefinitionDto.getInputFormatType());
			} else if (serviceDefinitionDto.getInputFormatType().equalsIgnoreCase("JSON2XML")) {
				replaceDomDataBymappingV1(doc, xpath, fullPayload,
						new org.json.JSONObject(serviceDefinitionDto.getReqMapping()), output, serviceDefinitionDto.getInputFormatType());
			}
			

			DOMSource domSource = new DOMSource(doc);
			StringWriter writer = new StringWriter();
			StreamResult result = new StreamResult(writer);
			TransformerFactory tf = TransformerFactory.newInstance();
			Transformer transformer = tf.newTransformer();
			transformer.transform(domSource, result);
			output = writer.toString();
		} else {
			TemplateManager templateManager = new TemplateManager();
			Map<String, Object> data = new HashMap<>();
			data.put("input", fullPayload);
			reqHeaders.keySet().forEach(key -> {
				data.put(key.toString(), reqHeaders.get(key).toString());
			});
			TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build()
					.getStaticModels();
			data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));
			output = templateManager.processTemplate(templatepath, templateName, data);
		}

		return output;
	}
	
	public String process1(String templatepath, String templateName, String fullPayload, JSONObject reqHeaders,
			ServiceDefinitionDTO serviceDefinitionDto) throws Exception {
		
		String output = "";
		
		if (serviceDefinitionDto.getManualMapping() != null && serviceDefinitionDto.getManualMapping()) {
			output = serviceDefinitionDto.getDestinationRequestFileData();
			
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			DocumentBuilder builder = factory.newDocumentBuilder();
			Document doc = null;
			XPathFactory xPathfactory = XPathFactory.newInstance();
			XPath xpath = xPathfactory.newXPath();
			
//			replaceDomDataBymapping(doc, xpath, new org.json.JSONObject(fullPayload),
//					new org.json.JSONObject(serviceDefinitionDto.getReqMapping()));
			if (serviceDefinitionDto.getInputFormatType().equalsIgnoreCase("XMLTOXML")) {
				doc = builder.parse(new ByteArrayInputStream(fullPayload.getBytes()));
				replaceDomDataBymappingV1(doc, xpath, fullPayload.toString(),
						new org.json.JSONObject(serviceDefinitionDto.getReqMapping()), output, serviceDefinitionDto.getInputFormatType());
			} else if (serviceDefinitionDto.getInputFormatType().equalsIgnoreCase("JSONTOXML")) {
				doc = builder.parse(new ByteArrayInputStream(output.getBytes()));
				replaceDomDataBymappingV1(doc, xpath, fullPayload,
						new org.json.JSONObject(serviceDefinitionDto.getReqMapping()), output, serviceDefinitionDto.getInputFormatType());
			}
			
			
			DOMSource domSource = new DOMSource(doc);
			StringWriter writer = new StringWriter();
			StreamResult result = new StreamResult(writer);
			TransformerFactory tf = TransformerFactory.newInstance();
			Transformer transformer = tf.newTransformer();
			transformer.transform(domSource, result);
			output = writer.toString();
		} else {
			TemplateManager templateManager = new TemplateManager();
			Map<String, Object> data = new HashMap<>();
			data.put("input", fullPayload);
			reqHeaders.keySet().forEach(key -> {
				data.put(key.toString(), reqHeaders.get(key).toString());
			});
			TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build()
					.getStaticModels();
			data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));
			output = templateManager.processTemplate(templatepath, templateName, data);
		}
		
		return output;
	}

	/**
	 * Method to replace the data in request xml from json
	 * 
	 * @param doc
	 * @param xpath
	 * @param payload
	 * @param mapping
	 * @param destReqFileDataObj
	 * @param inputFormatType 
	 * @return
	 */
	private Document replaceDomDataBymappingV1(Document doc, XPath xpath, String payload,
			org.json.JSONObject mapping, String destReqFileDataObj, String inputFormatType) {
		
		List<String> pathList = null;
		if(inputFormatType.equalsIgnoreCase("XMLTOXML")) {
			pathList = JsonUtil.getXmlPathsFromXml(payload.toString());
		} else {
			pathList = JsonUtil.getJsonPathsFromJson(payload.toString());
		}
				
		Map<String, Map<String, Object>> pathKeyMap = new HashMap<>();
		for (String destPathKey : pathList) {
			String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", destPathKey);
			JSONArray mappedJson = JsonPath.read(mapping.toString(), mappedJsonQuery);
			if (!mappedJson.isEmpty()) {

				org.json.JSONObject mappedJsonObj = new org.json.JSONObject(new org.json.JSONArray(mappedJson.toJSONString()).getJSONObject(0).toString());
				
				Object destMappedPathkey = JsonPath.read(mappedJsonObj.toString(), "$.path");
				Object payloadMappedPathKey = JsonPath.read(mappedJsonObj.toString(), "$.mapping.path");
				
				replaceDataWithMappedKeys(destMappedPathkey, payloadMappedPathKey, mappedJson, mapping, payload, doc, xpath, inputFormatType);
				Map<String, Object> detailsMap = new HashMap<>();
				detailsMap.put("payloadMappedPathKey", payloadMappedPathKey);
				detailsMap.put("mappedJson", mappedJson);
				pathKeyMap.put(destPathKey, detailsMap);
			} else {
				String path1 = destPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].").replaceAll("(\\w+:)(\\w+)", "/*[local-name()='$2']").replaceAll("\\.", "/");
				path1 = updatePathForXmlNodes(path1);
				System.out.println("similar key, path " + destPathKey);
				String similarKey = getRequestSimilarKey(pathKeyMap, destPathKey);
				System.out.println("similar key " + similarKey);
				if(Objects.nonNull(similarKey)) {
					mappedJson = (net.minidev.json.JSONArray) pathKeyMap.get(similarKey).get("mappedJson");
					org.json.JSONObject mappedJsonObj = new org.json.JSONObject(new org.json.JSONArray(mappedJson.toJSONString()).getJSONObject(0).toString());
					Object payloadMappedPathKey = JsonPath.read(mappedJsonObj.toString(), "$.mapping.path");
					if(destPathKey.matches("([a-zA-Z0-9_-]+[.0-9])(.*)")) {
						payloadMappedPathKey = replaceSrcIndexes(destPathKey, payloadMappedPathKey.toString());
					}
						
					replaceDataWithMappedKeys(destPathKey.toString(), payloadMappedPathKey, mappedJson, mapping, payload, doc, xpath, inputFormatType);
				}
			}
		}
		return null;
	}
	
	private String updatePathForXmlNodes(String selectedPath) {
		String regex = "(\\D)(\\d)(\\D)";

		// Compile the pattern
		Pattern pattern = Pattern.compile(regex);
		Matcher matcher = pattern.matcher(selectedPath);

		// StringBuilder to store the result
		StringBuilder result = new StringBuilder();

		// Start position for the next append
		int lastAppendPosition = 0;

		// Iterate over all matches
		while (matcher.find()) {
			// Append the part before the match
			result.append(selectedPath, lastAppendPosition, matcher.start());

			// Get the matched groups
			String firstChar = matcher.group(1);
			String digit = matcher.group(2);
			String thirdChar = matcher.group(3);

			// Increment the digit
			int incrementedDigit = Integer.parseInt(digit) + 1;

			// Append the new value to the result
			result.append(firstChar).append(incrementedDigit).append(thirdChar);

			// Update the last append position
			lastAppendPosition = matcher.end();
		}

		// Append the remaining part of the string
		result.append(selectedPath.substring(lastAppendPosition));
		return result.toString();
	}

	public void replaceDataWithMappedKeys(Object destPathkey, Object payloadPathKey, net.minidev.json.JSONArray mappedJson, org.json.JSONObject mappingObj, String fullPayload, Document doc, XPath xpath, String inputFormatType) {
		if (!mappedJson.isEmpty()) {
			// get the mapped json object
			
			try {
				String destXmlPath = destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].").replaceAll("(\\w+:)(\\w+)", "/*[local-name()='$2']").replaceAll("\\.", "/");
				destXmlPath = updatePathForXmlNodes(destXmlPath);
				NodeList nodes = (NodeList) xpath.evaluate(destXmlPath, doc, XPathConstants.NODESET);
				
				Object replaceValue = "";
				if (inputFormatType.equalsIgnoreCase("XMLTOXML")) {
					String payloadXmlPath = payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].").replaceAll("(\\w+:)(\\w+)", "/*[local-name()='$2']").replaceAll("\\.", "/");
					payloadXmlPath = updatePathForXmlNodes(payloadXmlPath);
					
					System.out.println("mapped json, path " + destXmlPath);
					replaceValue = getPayloadPathValueFromXml(fullPayload, payloadXmlPath, mappingObj, destXmlPath, doc, xpath);
				} else {
					replaceValue = getPayloadPathValue(fullPayload, destPathkey.toString(), mappingObj, destPathkey.toString());
				}
				if (nodes == null || nodes.getLength() == 0) {
	                // Node doesn't exist, so we need to create it
	                System.out.println("Node not found. Creating new node.");
	                
	                // Create the new node and set its value
	                String[] pathElements = destXmlPath.toString().split("/");
	                for (int i = 1; i < pathElements.length; i++) {
	                	if(pathElements[i].matches("\\w+\\[\\d+\\]")) {
	                		Node parentNode = findChildNodeByName(doc.getDocumentElement(), pathElements[i - 1]);
	                		String arrayParentPath = getArrayParentPath(destPathkey.toString());
    	                	NodeList arrayChildNodes = (NodeList) xpath.evaluate(arrayParentPath, doc, XPathConstants.NODESET);
    	                	
	                		Node arrayChild = null;
	                		
	                		if(Objects.nonNull(arrayChildNodes.item(0)))
	                			arrayChild = arrayChildNodes.item(0);
	                		else 
	                			arrayChild = doc.createElement(pathElements[i].replaceAll("\\[\\d+\\]", ""));
	                		
	                		for (int j = i + 1; j < pathElements.length; j++) {
	                			Node arrayElement = doc.createElement(pathElements[j]);
	                			arrayElement.setTextContent(replaceValue.toString());
	                			arrayChild.appendChild(arrayElement);
	                		}
	                		parentNode.appendChild(arrayChild);
	                	}
	                }
	                System.out.println("Node not found. Creating new node.");
				} else {
					if(nodes.item(0).getFirstChild() == null)
						nodes.item(0).setTextContent(replaceValue.toString());
					else 
						nodes.item(0).getFirstChild().setNodeValue(replaceValue.toString());
				}
			} catch (Exception e) {
				if (e instanceof PathNotFoundException) {
					try {
						NodeList nodes = (NodeList) xpath.evaluate(destPathkey.toString(), doc, XPathConstants.NODESET);
						if(Objects.nonNull(nodes.item(0)) && Objects.nonNull(nodes.item(0).getFirstChild()))
							nodes.item(0).getFirstChild().setNodeValue( "");
					} catch (XPathExpressionException | DOMException e1) {
						e1.printStackTrace();
					}
				}
				e.printStackTrace();
			}
		}
	}
	
	private String getArrayParentPath(String actualPath) {
		String regex = "([\\w\\/]+\\/\\w+\\[\\d+\\])";
		Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(actualPath);
        if (matcher.find()) {
            return matcher.group(1);
        }
		return actualPath;
	}
	
	private Node findChildNodeByName(Node parentNode, String nodeName) {
        NodeList childNodes = parentNode.getChildNodes();
        for (int i = 0; i < childNodes.getLength(); i++) {
            Node childNode = childNodes.item(i);
            if (childNode.getNodeName().equals(nodeName)) {
                return childNode;
            }
        }
        return null;
    }
	
	public void replaceDataWithEmpty(Object destPathkey, Document doc, XPath xpath) {
		
		try {
			NodeList nodes = (NodeList) xpath.evaluate(destPathkey.toString(), doc, XPathConstants.NODESET);
			nodes.item(0).getFirstChild().setNodeValue("");
		} catch (Exception e) {
			if (e instanceof PathNotFoundException) {
				try {
					NodeList nodes = (NodeList) xpath.evaluate(destPathkey.toString(), doc, XPathConstants.NODESET);
					nodes.item(0).getFirstChild().setNodeValue( "");
				} catch (XPathExpressionException | DOMException e1) {
					e1.printStackTrace();
				}
			}
			e.printStackTrace();
		}
	}
	
	private String getRequestSimilarKey(Map<String, Map<String, Object>> pathKeyMap, String path) {
//		acdetails.accountDetails.accountSummaryDetails.1.MOBILE_NUMBER
		String regex = path.replaceAll("([0-9]+)", "\\\\d+");
		System.out.println("regex " + regex);
        Pattern pattern = Pattern.compile(regex);

        // Iterate over the keys of the map
        for (String key : pathKeyMap.keySet()) {
            Matcher matcher = pattern.matcher(key);
            if (matcher.matches()) {
            	return key;
            } 
        }
        
        return null;
	}
	
	private List<String> getResponseSimilarKey(List<String> payloadPaths, String path) {
		List<String> matchedPaths = new ArrayList<>();
		String regex = path.replaceAll("([0-9]+)", "\\\\d+");
        Pattern pattern = Pattern.compile(regex);
        for (String key : payloadPaths) {
            Matcher matcher = pattern.matcher(key);
            if (matcher.matches()) {
            	matchedPaths.add(key);
            } 
        }
		return matchedPaths;
	}
	
	public String replaceSrcIndexes(String destPathKey, String srcPathKey) {
		// Use regular expression to extract the number
		String number = extractNumber(destPathKey);
		srcPathKey = srcPathKey.replaceFirst("\\d+", number);
		return srcPathKey;
	}
	
	public String replaceDestinationIndexes(String destPathKey, String srcPathKey) {
		// Use regular expression to extract the number
		String number = extractNumber(srcPathKey);
		destPathKey = destPathKey.replaceFirst("\\d+", number);
		return destPathKey;
	}
	
	private String extractNumber(String input) {
        // Use regular expression to extract the number
        String regex = "(.*)([0-9]+)(.*)";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(input);

        // Check if the pattern matches and extract the number
        if (matcher.matches()) {
            return matcher.group(2); // Extract the first group (the number)
        } else {
            throw new IllegalArgumentException("Input does not match expected pattern.");
        }
    }

	/**
	 * Method to replace the data in response json from xml
	 * 
	 * @param payload
	 * @param mapping
	 * @param srcResFileDataObj
	 * @return
	 */
	public org.json.JSONObject replaceDataByMappingV1(String payload, org.json.JSONObject mapping,
			org.json.JSONObject srcResFileDataObj) {
		// get list of paths available on the json from file data
		List<String> pathList = JsonUtil.getJsonPathsFromJson(srcResFileDataObj.toString());
		DocumentContext destContext = JsonPath.using(jPathConfiguration).parse(srcResFileDataObj);
		for (String destPathKey : pathList) {
			// create path for finding the value in mapping json
			String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", destPathKey);
			JSONArray mappedJson = JsonPath.read(mapping.toString(), mappedJsonQuery);
			if (!mappedJson.isEmpty()) {
				// get the mapped json object
				org.json.JSONObject mappedJsonObj = new org.json.JSONObject(
						new org.json.JSONArray(mappedJson.toJSONString()).getJSONObject(0).toString());
				Object destPathkey = JsonPath.read(mappedJsonObj.toString(), "$.path");
				Object payloadPathKey = JsonPath.read(mappedJsonObj.toString(), "$.mapping.path");
				try {
					// get the value to be replaced
					Object replaceValue = getPayloadPathValue(payload, payloadPathKey, mapping, destPathkey.toString());
					destContext.set(
							JsonPath.compile(
									"$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
							replaceValue);
				} catch (Exception e) {
					if (e instanceof PathNotFoundException) {
						logger.info(String.format("%1s not found for == %2s", payloadPathKey.toString(), destPathkey));
					}
					e.printStackTrace();
				}
			}
		}
		return srcResFileDataObj;
	}
	
	public org.json.JSONObject replaceResponseDataByMapping(org.json.JSONObject respObj, org.json.JSONObject fileData,
			org.json.JSONObject mappingObj) {
		// get list of paths available on the json from file data
		List<String> pathList = JsonUtil.getJsonPathsFromJson(respObj.toString());
		List<String> payloadPathList = JsonUtil.getJsonPathsFromJson(respObj.toString());
		DocumentContext destContext = JsonPath.using(jPathConfiguration).parse(fileData);
		Map<String, Map<String, Object>> pathKeyMap = new HashMap<>();
		for (String destPathKey : pathList) {
			// create path for finding the value in mapping json
			String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", destPathKey);
			net.minidev.json.JSONArray mappedJson = JsonPath.read(mappingObj.toString(), mappedJsonQuery);
			if (!mappedJson.isEmpty()) {
				org.json.JSONObject mappedJsonObj = new org.json.JSONObject(new org.json.JSONArray(mappedJson.toJSONString()).getJSONObject(0).toString());
				Object destMappedPathkey = JsonPath.read(mappedJsonObj.toString(), "$.path");
				Object payloadMappedPathKey = JsonPath.read(mappedJsonObj.toString(), "$.mapping.path");
				replaceDataWithMappedKeys(destMappedPathkey, payloadMappedPathKey, mappedJson, mappingObj, respObj.toString(), destContext);
				List<String> similarKeys = getResponseSimilarKey(payloadPathList, payloadMappedPathKey.toString());
				for (String similarKey : similarKeys) {
					if(!similarKey.equalsIgnoreCase(payloadMappedPathKey.toString())) {
						String destinationPathKey = replaceDestinationIndexes(destPathKey, similarKey);
						replaceResponseDataWithMappedKeys(destinationPathKey, similarKey, mappedJson, mappingObj, respObj, destContext);
					}
				}
			}
			
		}
		return respObj;
	}
	
	public void replaceDataWithMappedKeys(Object destPathkey, Object payloadPathKey, net.minidev.json.JSONArray mappedJson, org.json.JSONObject mappingObj, String fullPayload, DocumentContext destContext) {
		if (!mappedJson.isEmpty()) {
			// get the mapped json object
			try {
				// get the value to be replaced
				Object replaceValue = getPayloadPathValue(fullPayload, payloadPathKey, mappingObj, destPathkey.toString());
				JsonPath compiledPath = JsonPath.compile(
						"$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
				try {
					destContext.read(compiledPath.getPath());
					destContext.set(compiledPath, replaceValue);
				} catch (Exception e) {
					destContext.add(compiledPath, replaceValue);
				}
				
			} catch (Exception e) {
				if (e instanceof PathNotFoundException) {
					logger.info(String.format("%1s not found for == %2s", payloadPathKey.toString(), destPathkey));
				}
				e.printStackTrace();
			}
		}
	}
	
	public void replaceResponseDataWithMappedKeys(Object destPathkey, Object payloadPathKey, net.minidev.json.JSONArray mappedJson, org.json.JSONObject mappingObj, org.json.JSONObject fullPayload, DocumentContext destContext) {
		if (!mappedJson.isEmpty()) {
			// get the mapped json object
			try {
				// get the value to be replaced
				Object replaceValue = getPayloadPathValue(fullPayload.toString(), payloadPathKey, mappingObj, destPathkey.toString());
				
				JsonPath compiledPath = JsonPath.compile(
						"$.".concat(destPathkey.toString()).replaceAll("(\\.)(\\d+)(\\.)", "[$2]"));
				try {
					destContext.read(compiledPath.getPath());
					destContext.set(compiledPath, replaceValue);
				} catch (Exception e) {
					try {
						Object objPath = destPathkey.toString().substring(0, destPathkey.toString().lastIndexOf("."));
						String keyName = destPathkey.toString().substring(destPathkey.toString().lastIndexOf(".") + 1);
						String replacedPath = "$.".concat(objPath.toString()).replaceAll("(\\.)(\\d+)", "[$2]");
						compiledPath = JsonPath.compile(replacedPath);
						destContext.read(compiledPath.getPath());
						destContext.put(compiledPath, keyName, replaceValue);
					} catch (Exception ex) {
						if (ex instanceof PathNotFoundException) {
							logger.info(String.format("%1s not found for == %2s", payloadPathKey.toString(), destPathkey));
							String objPath = destPathkey.toString().substring(0, destPathkey.toString().indexOf("."));
							String keyName = destPathkey.toString().substring(destPathkey.toString().lastIndexOf(".") + 1);
							compiledPath = JsonPath.compile("$.".concat(objPath));
							JSONObject jObj = new JSONObject();
							jObj.put(keyName, replaceValue);
							Object newNode = JsonPath.parse(jObj.toJSONString()).json();
							destContext.add(compiledPath, newNode);
						}
					}
				}
				
			} catch (Exception e) {
				if (e instanceof PathNotFoundException) {
					logger.info(String.format("%1s not found for == %2s", payloadPathKey.toString(), destPathkey));
				}
				e.printStackTrace();
			}
		}
	}

	private Document replaceDomDataBymapping(Document doc, XPath xpath, org.json.JSONObject payload,
			org.json.JSONObject mapping) {
		if (doc != null && payload != null && mapping != null) {
			DocumentContext payloadContext = JsonPath.using(jPathConfiguration).parse(payload);
			for (Object key : mapping.keySet()) {
				// based on you key types
				String keyStr = (String) key;
				Object keyValue = mapping.get(keyStr);
				if (keyValue instanceof org.json.JSONObject) {
					if (((org.json.JSONObject) keyValue).has("mapping")) {
						Object destPathkey = JsonPath.read(keyValue.toString(), "$.path");
						Object payloadPathKey = JsonPath.read(keyValue.toString(), "$.mapping.path");
						String path1 = destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]")
								.replaceAll("(\\w+:)(\\w+)", "/*[local-name()='$2']").replaceAll("\\.", "/");
						try {

							System.out.println(path1);
							NodeList nodes = (NodeList) xpath.evaluate(path1, doc, XPathConstants.NODESET);
							Object replaceValue = getPayloadPathValue(payload.toString(), payloadPathKey, mapping,
									destPathkey.toString());
//							Object replaceValue = JsonPath.read(payload.toString(),
//									"$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
//							if(!StringUtils.hasLength((String)replaceValue))
//								replaceValue = 0;

							nodes.item(0).getFirstChild().setNodeValue(replaceValue.toString());
						} catch (Exception e) {
							if (e instanceof PathNotFoundException) {
								try {
									NodeList nodes = (NodeList) xpath.evaluate(path1, doc, XPathConstants.NODESET);
									nodes.item(0).getParentNode().removeChild(nodes.item(0));
//									doc.removeChild(nodes.item(0));
								} catch (XPathExpressionException e1) {
									e1.printStackTrace();
								} catch (DOMException e1) {
									e1.printStackTrace();
								}
								payloadContext.set(
										JsonPath.compile("$.".concat(
												payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
										"0");
							}
							e.printStackTrace();
						}
					} else {
//						responseObject = destContext.json();
						replaceDomDataBymapping(doc, xpath, payload, (org.json.JSONObject) keyValue);
					}
				} else if (keyValue instanceof org.json.JSONArray) {
					org.json.JSONArray keyValArray = (org.json.JSONArray) keyValue;
					for (int i = 0; i < keyValArray.length(); i++) {
						Object arrayVal = keyValArray.get(i);
						if (arrayVal instanceof JsonObject) {
							for (Object arrayChildObjKey : ((org.json.JSONObject) arrayVal).keySet()) {
								Object arrayChildObj = ((org.json.JSONObject) arrayVal)
										.get(arrayChildObjKey.toString());
								if (arrayChildObj instanceof org.json.JSONObject
										&& ((org.json.JSONObject) arrayChildObj).has("mapping")) {
									Object destPathkey = JsonPath.read(arrayChildObj.toString(), "$.path");
									Object payloadPathKey = JsonPath.read(arrayChildObj.toString(), "$.mapping.path");
									try {
										NodeList nodes = (NodeList) xpath
												.evaluate(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]")
														.replaceAll("(\\w+:)(\\w+)", "/*[local-name()='$2']")
														.replaceAll("\\.", "/"), doc, XPathConstants.NODESET);
										nodes.item(0).getFirstChild().setNodeValue(
												JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString()
														.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))));
//										destContext.set(JsonPath.compile("$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
//												JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString().toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))));
									} catch (Exception e) {
										// TODO Auto-generated catch block
										if (e instanceof PathNotFoundException) {
											payloadContext.set(JsonPath.compile("$.".concat(
													payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
													"");
										}
										e.printStackTrace();
									}
								}
							}
						}
					}
				}
			}
			return doc;
		}
		return null;
	}

	public String processXmlResponse(String templatePath, String templateName, String xmlString) throws Exception {
		TemplateManager templateManager = new TemplateManager();

		// String xmlString = new
		// String(Files.readAllBytes(Paths.get("src/main/resources/example1.xml")));
		NodeModel xmlNodeModel = NodeModel.parse(new InputSource(new StringReader(xmlString)));

		Map<String, Object> data = new HashMap<>();
		data.put("xml", xmlNodeModel);

		// String jsonResponse = templateManager.processTemplate("xml2json", data);
		String jsonResponse = templateManager.processTemplate(templatePath, templateName, data);
		return jsonResponse;
	}

	public String processXmlResponseToJson(String templatePath, String templateName, String jsonString)
			throws Exception {
		TemplateManager templateManager = new TemplateManager();

		Map<String, Object> data = new HashMap<>();
		data.put("input", jsonString);

		TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build()
				.getStaticModels();
		data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));

		return templateManager.processTemplate(templatePath, templateName, data);
	}

	public static void maina(String... args) throws Exception {
		TemplateManager templateManager = new TemplateManager();

		String input = new String(Files.readAllBytes(Paths.get("src/main/resources/example.json")));

		Map<String, Object> data = new HashMap<>();
		data.put("input", input);

		TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build()
				.getStaticModels();
		data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));

		String output = templateManager.processTemplate("json2xml", data);

		System.out.println(output);
	}

	public org.json.JSONObject replaceDataByMapping(org.json.JSONObject responseObject, org.json.JSONObject payload,
			org.json.JSONObject mapping) {
		if (responseObject != null && payload != null && mapping != null) {
			DocumentContext destContext = JsonPath.using(jPathConfiguration).parse(responseObject);
			DocumentContext payloadContext = JsonPath.using(jPathConfiguration).parse(payload);
			Object fault = null;
			try {
				fault = JsonPath.read(payload.toString(), "$['soap:Envelope']['soap:Body']['soap:Fault']");
			} catch (PathNotFoundException e2) {
				// e2.printStackTrace();
				logger.info(e2.getMessage());
			}
			if (fault != null) {
				DocumentContext context2 = JsonPath.using(jPathConfiguration).parse("{}");
				// add your JSON to the root of the object:
				context2.put(JsonPath.compile("$"), "error", fault);
				return context2.json();
			}
			for (Object key : mapping.keySet()) {
				// based on you key types
				String keyStr = (String) key;
				Object keyValue = mapping.get(keyStr);
				if (keyValue instanceof org.json.JSONObject) {
					if (((org.json.JSONObject) keyValue).has("mapping")) {
						Object destPathkey = JsonPath.read(keyValue.toString(), "$.path");
						Object payloadPathKey = JsonPath.read(keyValue.toString(), "$.mapping.path");
						String path1 = destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]")
								.replaceAll("(\\w+:)(\\w+)", "/*[local-name()='$2']").replaceAll("\\.", "/");
						Object payloadPathValue = null;
						try {
							payloadPathValue = getPayloadPathValue(payload.toString(), payloadPathKey, mapping,
									destPathkey.toString());
							destContext.set(
									JsonPath.compile("$."
											.concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
									payloadPathValue);
						} catch (Exception e) {
							if (e instanceof PathNotFoundException) {
								destContext.set(JsonPath.compile(
										"$.".concat(destPathkey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
										"");
							}
							e.printStackTrace();
						}
					} else {
						responseObject = destContext.json();
						replaceDataByMapping(responseObject, payload, (org.json.JSONObject) keyValue);
					}
				} else if (keyValue instanceof org.json.JSONArray) {
					org.json.JSONArray keyValArray = (org.json.JSONArray) keyValue;
					for (int i = 0; i < keyValArray.length(); i++) {
						Object arrayVal = keyValArray.get(i);
						if (arrayVal instanceof JsonObject) {
							for (Object arrayChildObjKey : ((org.json.JSONObject) arrayVal).keySet()) {
								Object arrayChildObj = ((org.json.JSONObject) arrayVal)
										.get(arrayChildObjKey.toString());
								if (arrayChildObj instanceof org.json.JSONObject
										&& ((org.json.JSONObject) arrayChildObj).has("mapping")) {
									Object destPathkey = JsonPath.read(arrayChildObj.toString(), "$.path");
									Object payloadPathKey = JsonPath.read(arrayChildObj.toString(), "$.mapping.path");
									try {
										destContext.set(
												JsonPath.compile("$.".concat(destPathkey.toString()
														.replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
												JsonPath.read(payload.toString(), "$.".concat(payloadPathKey.toString()
														.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))));
									} catch (Exception e) {
										// TODO Auto-generated catch block
										if (e instanceof PathNotFoundException) {
											payloadContext.set(JsonPath.compile("$.".concat(
													payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2]."))),
													"");
										}
										e.printStackTrace();
									}
								}
							}
						}
					}
				}
			}
			return responseObject;
		}
		return null;
	}

	private Object getPayloadPathValue1(org.json.JSONObject payload, Object payloadPathKey, org.json.JSONObject mapping,
			String replacePath) {
		Object payloadPathValue = JsonPath.read(payload.toString(),
				"$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
		if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
			String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", replacePath);
			JSONArray mappedJson = JsonPath.read(mapping.toString(), mappedJsonQuery);
			payloadPathValue = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.defaultValue");
		}
		if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
			payloadPathValue = "";
		}
		return payloadPathValue;
	}

	private Object getPayloadPathValue(String payload, Object payloadPathKey, org.json.JSONObject mapping,
			String replacePath) {
		Object payloadPathValue = null;
		
		try {
			payloadPathValue = JsonPath.read(payload.toString(),
					"$.".concat(payloadPathKey.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
		} catch (Exception e1) {
			e1.printStackTrace();
		}

		if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
			String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", replacePath);
			JSONArray mappedJson = JsonPath.read(mapping.toString(), mappedJsonQuery);
			try {
				logger.info("Obtaining default value from mapping");
				if(mappedJson.size() > 0) {
					payloadPathValue = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.defaultValue");
					if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
						logger.info("Obtaining alternative value from mapping");
						Object alternativePath = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.alternativeFieldName");
						payloadPathValue = JsonPath.read(payload.toString(),
								"$.".concat(alternativePath.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
				try {
					logger.info("Obtaining alternative value from mapping");
					Object alternativePath = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.alternativeFieldName");
					payloadPathValue = JsonPath.read(payload.toString(),
							"$.".concat(alternativePath.toString().replaceAll("(\\.)(\\d+)(\\.)", "[$2].")));
				} catch (Exception e2) {
					e2.printStackTrace();
				}
			}
		}

		if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
			payloadPathValue = "";
		}

		return payloadPathValue;
	}
	
	private Object getPayloadPathValueFromXml(String payload, Object payloadPathKey, org.json.JSONObject mapping,
			String replacePath, Document doc, XPath xpath) {
		Object payloadPathValue = null;
		
		try {
			NodeList arrayChildNodes = (NodeList) xpath.evaluate(payloadPathKey.toString(), doc, XPathConstants.NODESET);
			payloadPathValue = arrayChildNodes.item(0).getFirstChild().getTextContent();
		} catch (Exception e1) {
			e1.printStackTrace();
		}
		
		if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
			String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", replacePath);
			JSONArray mappedJson = JsonPath.read(mapping.toString(), mappedJsonQuery);
			try {
				logger.info("Obtaining default value from mapping");
				if(mappedJson.size() > 0) {
					payloadPathValue = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.defaultValue");
					if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
						logger.info("Obtaining alternative value from mapping");
						Object alternativePath = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.alternativeFieldName");
						NodeList arrayChildNodes = (NodeList) xpath.evaluate(payloadPathKey.toString(), doc, XPathConstants.NODESET);
						payloadPathValue = arrayChildNodes.item(0).getFirstChild().getTextContent();
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
				try {
					logger.info("Obtaining alternative value from mapping");
					Object alternativePath = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.alternativeFieldName");
					NodeList arrayChildNodes = (NodeList) xpath.evaluate(payloadPathKey.toString(), doc, XPathConstants.NODESET);
					payloadPathValue = arrayChildNodes.item(0).getFirstChild().getTextContent();
				} catch (Exception e2) {
					e2.printStackTrace();
				}
			}
		}
		
		if (Objects.isNull(payloadPathValue) || payloadPathValue.toString().isEmpty()) {
			payloadPathValue = "";
		}
		
		return payloadPathValue;
	}
	
	
}
