package com.finscape.xmltransformer.utils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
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
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;

import org.json.JSONObject;
import org.json.XML;
import org.json.simple.JSONArray;
import org.springframework.util.StringUtils;
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.spi.json.GsonJsonProvider;

import lombok.extern.log4j.Log4j2;

@Log4j2
public class JsonUtil {

	private JsonUtil() {

	}

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
	private static final com.jayway.jsonpath.Configuration jPathConfiguration = com.jayway.jsonpath.Configuration
			.builder().jsonProvider(new GsonJsonProvider())/* .mappingProvider(new JacksonMappingProvider()) */
			.build();

	public static Map<String, Object> jsonToMap(String json) throws IOException {
		return OBJECT_MAPPER.readValue(json, new TypeReference<HashMap<String, Object>>() {
		});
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
			object = (object.length() == 1 && object.has("root")) ? object.getJSONObject("root") : object;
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
			jsonPath = StringUtils.hasLength(parentPath) ? (parentPath + "." + key) : key;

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
			jsonPath = parentPath + "." + i;

			if (value instanceof JSONArray) {
				readArray((org.json.JSONArray) value, jsonPath, pathList);
			} else if (value instanceof JSONObject) {
				readObject((org.json.JSONObject) value, jsonPath, pathList);
			} else { // is a value
				pathList.add(jsonPath);
			}
		}
	}
	
	public static String isXMLInput(String payloadTransaction) {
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
	
	public static String updateKeys(String input) throws Exception {
		final String regex = "(\\\"[\\w:\\.-]*\\\":\\s*)";
		final Pattern pattern = Pattern.compile(regex, Pattern.MULTILINE);
		final Matcher matcher = pattern.matcher(input);

		while (matcher.find()) {
			String key = matcher.group(0);
			String modifiedKey = org.apache.commons.lang3.StringUtils.substringBefore(org.apache.commons.lang3.StringUtils.substringAfter(key, "\""), "\":");
			if (modifiedKey.contains(":"))
				modifiedKey = modifiedKey.replace(":", org.apache.commons.lang3.StringUtils.EMPTY);
			if (modifiedKey.contains("-"))
				modifiedKey = modifiedKey.replace("-", "_");
			if (modifiedKey.contains("."))
				modifiedKey = modifiedKey.replace(".", "_");

			input = input.replace(key, "\"" + modifiedKey + "\":");
		}

		return input;
	}
	
	public static String maskValues(String payload, String mapping) {
		String isXMLInputFlag = isXMLInput(payload);
		if("Y".endsWith(isXMLInputFlag)) {
			return maskXmlValues(payload, mapping);
		} else {
			if(mapping!=null && mapping.length()>0){
				return maskJsonValues(payload, mapping);
			} else {
				return payload;
			}
		}
	}

	public static String maskJsonValues(String payload, String mapping) {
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

	private static void replaceJsonNodeValues(JSONObject mappingObj, DocumentContext destContext, net.minidev.json.JSONArray mappedJson) {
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

	public static String maskXmlValues(String payload, String mapping) {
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

	private static void replaceXmlNodeValues(Document doc, XPath xpath, JSONObject payloadObj, JSONObject mappingObj,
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
	
	private static Object getMaskedPayloadPathValue(org.json.JSONObject mapping, String replacePath) {
		Object payloadPathValue = null;

		String mappedJsonQuery = String.format("$..[?(@.path == '%s')]", replacePath);
		net.minidev.json.JSONArray mappedJson = JsonPath.read(mapping.toString(), mappedJsonQuery);
		try {
			log.info("Obtaining mask value from mapping");
			payloadPathValue = JsonPath.read(mappedJson.get(0), "$.mapping.additionalDetails.mask");
			if (Objects.nonNull(payloadPathValue) && ((boolean)payloadPathValue)) {
				payloadPathValue = "**********";
			}
		} catch (Exception e) {
//			e.printStackTrace();
			log.error("Error while masking the request");
		}

		return payloadPathValue;
	}

	public static List<String> getXmlPathsFromXml(String xmlString) {
		DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder;
        List<String> paths = new ArrayList<>();
		try {
			builder = factory.newDocumentBuilder();
			Document document = builder.parse(new ByteArrayInputStream(xmlString.trim().getBytes(StandardCharsets.UTF_8)));
			String parentTag = document.getDocumentElement().getNodeName();
			getPaths(document.getDocumentElement(), parentTag, paths);
	        for (String path : paths) {
	            System.out.println(path);
	        }
		} catch (Exception e) {
			e.printStackTrace();
		}
		return paths;
	}
	
	private static void getPaths(Element element, String currentPath, List<String> paths) {
        NodeList children = element.getChildNodes();
        boolean hasChildElement = false;

        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Element) {
                hasChildElement = true;
                getPaths((Element) child, currentPath.isEmpty() ? child.getNodeName() : currentPath + "." + child.getNodeName(), paths);
            }
        }

        if (!hasChildElement) {
            paths.add(currentPath);
        }
    }
}
