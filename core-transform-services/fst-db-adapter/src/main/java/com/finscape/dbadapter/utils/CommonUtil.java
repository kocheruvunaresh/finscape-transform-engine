package com.finscape.dbadapter.utils;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.json.XML;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.finscape.dbadapter.freemarker.JsonUtil;
import com.finscape.dbadapter.freemarker.TemplateManager;

import freemarker.ext.beans.BeansWrapperBuilder;
import freemarker.template.Configuration;
import freemarker.template.TemplateHashModel;

@Service
public class CommonUtil {
	
    Logger logger = LoggerFactory.getLogger(CommonUtil.class);

	public JsonObject convertPayloadAsJSONObject(String payloadTransaction) {
		JsonObject json = new JsonObject();
		try {

			json = new Gson().fromJson(payloadTransaction, JsonObject.class);
			//Set<Entry<String, JsonElement>> entrySet = convertedObject.entrySet();
			//for (Map.Entry<String, JsonElement> entry : entrySet) {
			//	json.put(entry.getKey(), convertedObject.get(entry.getKey()));
			//}
		} catch (Exception e) {

			try {
				org.json.JSONObject responseObject = XML.toJSONObject(payloadTransaction);
				String convertedJson = updateKeys(responseObject.toString());
				json = new Gson().fromJson(convertedJson, JsonObject.class);
				System.out.println("convertedObject == " + json);
				//Set<Entry<String, JsonElement>> entrySet = convertedObject.entrySet();
				//for (Map.Entry<String, JsonElement> entry : entrySet) {
				//	json.put(entry.getKey(), convertedObject.get(entry.getKey()));
				//}
			} catch (Exception e1) {
				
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
				org.json.JSONObject responseObject = XML.toJSONObject(payloadTransaction);
				String convertedJson = updateKeys(responseObject.toString());
				json = new Gson().fromJson(convertedJson, JsonObject.class);
				System.out.println("convertedObject == " + json);
				isXMLInputFlag="Y";
			} catch (Exception e1) {
				isXMLInputFlag="N";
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

	public String applyFtl( String input, String ftlFileName, TemplateManager templateManager ) throws Exception
    {
	    String output = null;
        try
        {
            if( input != null )
            {
                Map<String, Object> data = new HashMap<>();
                data.put( "input", input );
    
                TemplateHashModel staticModels = new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build().getStaticModels();
                data.put("JsonUtil", staticModels.get(JsonUtil.class.getName()));
                output = templateManager.processTemplate( ftlFileName, data, templateManager.getTemplateDirectory()  );
            }
        }
        catch ( Exception e )
        {
            logger.error( "Failed to process ftl {} file for request json {}. Reason - {}", ftlFileName, input, e );
            throw new Exception("Template error occured while processing " + ftlFileName );
        }
        return output;
    }
	
}
