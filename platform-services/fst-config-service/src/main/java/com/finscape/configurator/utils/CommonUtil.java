package com.finscape.configurator.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.json.XML;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.finscape.configurator.service.ChannelService;

@Service
public class CommonUtil {
	static Logger logger = LoggerFactory.getLogger(CommonUtil.class);

	public String isXMLInput(String payload) {
		JsonObject json = new JsonObject();
		String isXMLInputFlag="JSONTOJSON";
		try {

			json = new Gson().fromJson(payload, JsonObject.class);
			isXMLInputFlag="JSONTOJSON";
		} catch (Exception e) {
			try {
				String jsonString = new Gson().fromJson(payload, String.class);
				json = new Gson().fromJson(jsonString, JsonObject.class);
				isXMLInputFlag="JSONTOJSON";
			} catch (Exception e2) {

				try {
					org.json.JSONObject responseObject = XML.toJSONObject(payload);
					String convertedJson = updateKeys(responseObject.toString());
					json = new Gson().fromJson(convertedJson, JsonObject.class);
					logger.info("XML convertedObject == " + json);
					isXMLInputFlag="XMLTOJSON";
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

	public String isXMLInputXMLAdapter(String payload) {
		JsonObject json = new JsonObject();
		String isXMLInputFlag = "JSONTOXML";
		try {

			json = new Gson().fromJson(payload, JsonObject.class);
			isXMLInputFlag = "JSONTOXML";
		} catch (Exception e) {
			try {
				String jsonString = new Gson().fromJson(payload, String.class);
				json = new Gson().fromJson(jsonString, JsonObject.class);
				isXMLInputFlag = "XMLTOXML";
			} catch (Exception e2) {

				try {
					org.json.JSONObject responseObject = XML.toJSONObject(payload);
					String convertedJson = updateKeys(responseObject.toString());
					json = new Gson().fromJson(convertedJson, JsonObject.class);
					logger.info("XML convertedObject == " + json);
					isXMLInputFlag = "XMLTOXML";
				} catch (Exception e1) {

				}
			}
		}
		return isXMLInputFlag;
	}
}
