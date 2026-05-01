package com.finscape.jsontransformer.util;

import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;

@Service
public class OsfCommonUtil {
	
	public String convertPayloadAsJSONObject(String payloadTransaction) {
		String main = "";
		try {

			   JsonElement jsonElement = JsonParser.parseString(payloadTransaction);

			if (jsonElement.isJsonObject()) {
				JsonObject jsonObject = jsonElement.getAsJsonObject();

				JsonObject header = jsonObject.get("header").getAsJsonObject();

				if (header.has("applicationName")) {
					main = header.get("applicationName").getAsString() + ",";
				}
				if (header.has("version")) {
					main = main + header.get("version").getAsString() + "/";
				}
				if (header.has("function")) {
					main = main + header.get("function").getAsString() + "/";
				}

				if (header.has("processOrValidate") && (header.has("noOfAuth") || header.has("gstControl"))) {
					main = main + header.get("processOrValidate").getAsString() + "/";
				} else {
					main = main + header.get("processOrValidate").getAsString() + ",";
				}
				if (header.has("gstControl")) {
					main = main + header.get("gstControl").getAsString() + "/";
				}
				if (header.has("noOfAuth")) {
					main = main + header.get("noOfAuth").getAsString() + ",";
				}
				if (header.has("userName")) {
					main = main + header.get("userName").getAsString() + "/";
				}
				if (header.has("password")) {
					main = main + header.get("password").getAsString() + "//";
				}
				if (header.has("company") && header.has("reversalRefNo")) {
					main = main + header.get("company").getAsString() + ",";
				} else {
					main = main + header.get("company").getAsString() + ",,";
				}

				if (header.has("reversalRefNo")) {
					main = main + header.get("reversalRefNo").getAsString();
				}

				System.out.println("main :" + main);
				JsonObject body = jsonObject.get("body").getAsJsonObject();
				for (String key : body.keySet()) {

					String value = body.get(key).getAsString();
					main = main + key + "=" + value + ",";

				}
			}
		} catch (Exception e) {
			System.out.println("convertedObject == " + e.getMessage());

			/*try {
				org.json.JSONObject responseObject = XML.toJSONObject(payloadTransaction);
				String convertedJson = updateKeys(responseObject.toString());
				json = new Gson().fromJson(convertedJson, JsonObject.class);
				System.out.println("convertedObject == " + json);
				
			} catch (Exception e1) {
				
			}*/
		}

		System.out.println("new main"+main);
		return main;
	}
	
	
	public String convertResponseAsJSONObject(String payloadTransaction) {
		
		boolean errorFld = false;
		
		JsonObject jsonObject = new JsonObject();
		
		if(payloadTransaction.equalsIgnoreCase("OFSERROR_TIMEOUT")) {
			jsonObject.addProperty("error0", "OFSERROR_TIMEOUT");
			jsonObject.addProperty("status", "failure");
			return jsonObject.toString();
		}
		
		String[] value = payloadTransaction.split("/");
		String[] error = new String[1] ;
		int checker = value[2].compareTo("0");
	
		if (checker < 0) {
			errorFld=true;
			for (int i =3 ;i<value.length;i++ ) {
				
				error[0] = value[i];
				
			}
		}else {
			
			for (int i =2 ;i<value.length;i++ ) {
				
				error[0] = value[i];
				
			}
			
			String[] pairs = error[0].split(",");
			
			
			Map<String, String> map = new HashMap<>();
			
			for (int i = 0; i < pairs.length; i++) {
			    if (i == 0) {
			        continue; 
			    }
			    String pair = pairs[i];
			    String[] keyValue = pair.split("=");
			    String key = keyValue[0];
			    String value1 = keyValue[1];
			    map.put(key, value1);
			}
			
			
			for (Map.Entry<String, String> entry : map.entrySet()) {
			    jsonObject.addProperty(entry.getKey(), entry.getValue());
			}
			jsonObject.addProperty("referenceNo", value[0]);
			jsonObject.addProperty("status", "SUCCESS");
			
		}
		
		
		
		if(errorFld) {
			String listOfErrors= error[0];
			String[] listerr =	listOfErrors.split(",");
			String[] errorlistToShow = new String[listerr.length] ;

			for(int j=0;j<listerr.length;j++) {
				errorlistToShow[j]=listerr[j];

			}
			
			for (int i = 0; i < errorlistToShow.length; i++) {
			    jsonObject.addProperty("error" + i, errorlistToShow[i]);
			}
			jsonObject.addProperty("referenceNo", value[0]);
			jsonObject.addProperty("status", "failure");
		}
		
		return jsonObject.toString();
		
	}

	public String socketData(String Value, ServiceDefinitionDTO definition)
	{
		SocketSendReceive sendReceive = new SocketSendReceive();
		String[] url =  definition.getRequestUrl().split(":");
		String ipAddr = url[0];
		String port = url[1];
		int portNo = Integer.parseInt(port);
		String resp = sendReceive.sendReceiveData(Value,ipAddr,portNo);
		return resp;
		
	}
	

}
