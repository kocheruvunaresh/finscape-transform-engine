package com.finscape.xmltransformer.service;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Authenticator;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.X509TrustManager;

import org.apache.commons.lang3.StringUtils;
import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.client5.http.ssl.TrustSelfSignedStrategy;
import org.apache.hc.core5.ssl.SSLContexts;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.finscape.xmltransformer.exception.CustomErrorDecoder;
import com.finscape.xmltransformer.utils.FeignClientProxy;
import com.finscape.xmltransformer.utils.JsonUtil;
import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.model.AuditTrail;

import feign.Client;
import feign.Feign;
import feign.Response;
import feign.auth.BasicAuthRequestInterceptor;
import feign.codec.Decoder;
import feign.codec.ErrorDecoder;

@Service
public class DestinationService
{
    private static final Logger logger = LoggerFactory.getLogger( DestinationService.class );

    public String executeJson2XmlServiceClient(ServiceDefinitionDTO serviceDefinitionDto, String transformedString, AuditTrail audit ) throws Exception
    {
        String response = null;
        BasicAuthRequestInterceptor basicAuthRequestInterceptor = null;
        audit.setDestinationRequest( transformedString );
        audit.setDestinationRequestDate( new Date() );
        audit.setUrl( serviceDefinitionDto.getServiceUrl() );
        
        long start = System.nanoTime();
        try
        {
            if ( serviceDefinitionDto != null )
            {
            	if("Y".equals(serviceDefinitionDto.getSslValidationStatus())) {
        			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
        			sslCertificateValidation.disableSslVerification();
        		}
                if ( "Basic".equalsIgnoreCase(serviceDefinitionDto.getAuthenticationScheme() ))
                {
                    basicAuthRequestInterceptor = new BasicAuthRequestInterceptor( serviceDefinitionDto.getUserId(), serviceDefinitionDto.getPassword() );
                }

                Map< String, Object > headers = new HashMap<>();
                headers.put("Content-Type", serviceDefinitionDto.getContentType());

                System.out.println( "++++++++++++++++++++++++" + serviceDefinitionDto.getServiceUrl() );
                //System.out.println( "++++++++++++++++++++++++" + jsonMapping.getHttpMethod() );
                //System.out.println( "++++++++++++++++++++++++" + jsonMapping.getUserId() + "pass" + jsonMapping.getPassword() );
                
                FeignClientProxy feignClientProxy = Feign.builder()
                        //.client( feignClient )
                        .errorDecoder( new CustomErrorDecoder() )
                        .requestInterceptor( basicAuthRequestInterceptor )
                        .target( FeignClientProxy.class, serviceDefinitionDto.getServiceUrl() );

                response = feignClientProxy.post( headers, transformedString );
                
                audit.setDestinationResponse( response.toString() );
                audit.setDestinationResponseDate( new Date() );
            }
        }
        catch ( Exception e )
        {
            logger.error( "Exception in destination service. Reason -", e );
            throw new Exception( e );
        }
        
        long end = System.nanoTime();
        long serviceTime = TimeUnit.NANOSECONDS.toMillis( end - start );
        audit.setServiceTime( serviceTime );
        
        return response;
    }

    public String invokeFCUBSServiceClient( ServiceDefinitionDTO serviceDefinitionDto, String transformedString, AuditTrail audit ) throws Exception
    {
        String response = null;
        audit.setDestinationRequest( transformedString );
        audit.setDestinationRequestDate( new Date() );
        audit.setUrl( serviceDefinitionDto.getServiceUrl() );
        
        try
        {
            if ( serviceDefinitionDto != null )
            {
            	if("Y".equals(serviceDefinitionDto.getSslValidationStatus())) {
        			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
        			sslCertificateValidation.disableSslVerification();
        		}
            	Map<String, Object> headers = new HashMap<>();
                headers.put("Content-Type", serviceDefinitionDto.getContentType());
                logger.info("ServiceUrl = {}" , serviceDefinitionDto.getServiceUrl());
                FeignClientProxy feignClientProxy = Feign.builder()
                        .client(feignClient())
                        .errorDecoder(new CustomErrorDecoder())
                        .target(FeignClientProxy.class, serviceDefinitionDto.getServiceUrl());

                response = feignClientProxy.post(headers, transformedString);
                logger.info("Response------------------");
                logger.info(response);
                
                audit.setDestinationResponse( response.toString() );
                audit.setDestinationResponseDate( new Date() );
            }
        }
        catch ( Exception e )
        {
            logger.error( "Exception in destination service. Reason - ", e );
            throw new Exception( e );
        }

        return response;
    }

	public String callAxisService( ServiceDefinitionDTO serviceDefinitionDto, String transformedString, AuditTrail audit ) throws Exception {
		logger.info("in callAxisService------------------");
		
		audit.setDestinationRequest(transformedString);
		audit.setDestinationRequestDate(new Date());
		audit.setUrl(serviceDefinitionDto.getServiceUrl());
	        
		if("Y".equals(serviceDefinitionDto.getSslValidationStatus())) {
			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
			sslCertificateValidation.disableSslVerification();
		}
		// Code to make a webservice HTTP request
		String responseString = "";
		String outputString = "";
		URL url = new URL(serviceDefinitionDto.getServiceUrl());
        logger.info("ServiceUrl -- {}", url);
		URLConnection connection = url.openConnection();
		HttpURLConnection httpConnt = (HttpURLConnection) connection;

		ByteArrayOutputStream bout = new ByteArrayOutputStream();

		byte[] buffer = new byte[transformedString.length()];
		buffer = transformedString.getBytes();
		bout.write(buffer);
		byte[] b = bout.toByteArray();
		String SOAPAction = "";
		httpConnt.setRequestProperty("Content-Type", serviceDefinitionDto.getContentType());
		httpConnt.setRequestProperty("SOAPAction", SOAPAction);
		httpConnt.setRequestMethod("POST");
		httpConnt.setDoOutput(true);
		httpConnt.setDoInput(true);

		OutputStream out = httpConnt.getOutputStream();
		out.write(b);
		out.close();
		InputStreamReader isr=null;
		
		if (100 <= httpConnt.getResponseCode() && httpConnt.getResponseCode() <= 399) {
			isr = new InputStreamReader(httpConnt.getInputStream(), Charset.forName("UTF-8"));
		} else {
			isr = new InputStreamReader(httpConnt.getErrorStream(), Charset.forName("UTF-8"));
		}
		
		logger.info(" ResponseCode == "+httpConnt.getResponseCode());
		BufferedReader in = new BufferedReader(isr);
		while ((responseString = in.readLine()) != null) {
			outputString = outputString + responseString;
		}
		logger.info("Response------------------");
		if(outputString !=null && outputString.length()>0) {
			outputString=outputString.replace("&lt;", "<").replace("&quot;", "\"").replace("&gt;", ">");
		}
		logger.info(outputString);
        
        audit.setDestinationResponse( outputString.toString() );
        audit.setDestinationResponseDate( new Date() );
		return outputString;
	}

	public String callAxisService_Https(ServiceDefinitionDTO serviceDefinitionDto, String transformedString, AuditTrail audit ) throws Exception {
		logger.info("in callAxisService_Https------------------");

		audit.setDestinationRequest(transformedString);
		audit.setDestinationRequestDate(new Date());
		audit.setUrl(serviceDefinitionDto.getServiceUrl());

		if("Y".equals(serviceDefinitionDto.getSslValidationStatus())) {
			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
			sslCertificateValidation.disableSslVerification();
		}
		// Code to make a webservice HTTP request
		String responseString = "";
		String outputString = "";
		URL url = new URL(serviceDefinitionDto.getServiceUrl());

		HttpsURLConnection con = null;
		
		if("Y".equalsIgnoreCase(serviceDefinitionDto.getProxyEnabledStatus() )) {
			Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(serviceDefinitionDto.getProxyIP(), serviceDefinitionDto.getProxyPort()));
			con = (HttpsURLConnection) url.openConnection(proxy);
			con.setReadTimeout(500000);
			con.setConnectTimeout(500000);
    	} else {
    		con = (HttpsURLConnection) url.openConnection();
    	}
		
		con.setRequestMethod(serviceDefinitionDto.getHttpMethod());
		con.setRequestProperty("Content-Type", serviceDefinitionDto.getContentType());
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
		BufferedReader in = new BufferedReader(isr);
		while ((responseString = in.readLine()) != null) {
			outputString = outputString + responseString;
		}
		logger.info("Response------------------");
		if (outputString != null && outputString.length() > 0) {
			outputString = outputString.replace("&lt;", "<").replace("&quot;", "\"").replace("&gt;", ">");
		}
		logger.info(outputString);
        audit.setDestinationResponse( outputString.toString() );
        audit.setDestinationResponseDate( new Date() );
		return outputString;
	}

	public String callHttpURLConnection(ServiceDefinitionDTO serviceDefinitionDto, String transformedString, AuditTrail audit ) throws Exception {
		logger.info("in callHttpURLConnection------------------");
		audit.setDestinationRequest(transformedString);
		audit.setDestinationRequestDate(new Date());
		audit.setUrl(serviceDefinitionDto.getServiceUrl());
		
		if("Y".equals(serviceDefinitionDto.getSslValidationStatus())) {
			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
			sslCertificateValidation.disableSslVerification();
		}
		// Code to make a webservice HTTP request
		String responseString = "";
		String outputString = "";
		URL url = new URL(serviceDefinitionDto.getServiceUrl());
        logger.info("ServiceUrl = {}, Method = {}, " , serviceDefinitionDto.getServiceUrl(), serviceDefinitionDto.getHttpMethod());
        
		HttpURLConnection con=null;

		if("Y".equalsIgnoreCase(serviceDefinitionDto.getProxyEnabledStatus() )) {
			Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(serviceDefinitionDto.getProxyIP(), serviceDefinitionDto.getProxyPort()));
			con = (HttpURLConnection) url.openConnection(proxy);
			con.setReadTimeout(500000);
			con.setConnectTimeout(500000);
    	} else {
    		con = (HttpURLConnection) url.openConnection();
    	}
		BufferedReader in=null;
		if("GET".equalsIgnoreCase(serviceDefinitionDto.getHttpMethod())) {
			con.setRequestProperty("Content-Type", serviceDefinitionDto.getContentType());
			in = new BufferedReader(new InputStreamReader(con.getInputStream()));
		} else {
			con.setRequestMethod(serviceDefinitionDto.getHttpMethod());
			con.setRequestProperty("Content-Type", serviceDefinitionDto.getContentType());
			if("Basic".equals(serviceDefinitionDto.getAuthenticationScheme())) {
				String encoded = Base64.getEncoder().encodeToString((serviceDefinitionDto.getUserId()+":"+serviceDefinitionDto.getPassword()).getBytes(StandardCharsets.UTF_8));
				con.setRequestProperty("Authorization", "Basic "+encoded);
			}
			
			con.setDoOutput(true);
			DataOutputStream wr = new DataOutputStream(con.getOutputStream());
			wr.writeBytes(transformedString);
			wr.flush();
			wr.close();
			InputStreamReader isr=null;
			try {
				isr = new InputStreamReader(con.getInputStream(), Charset.forName("UTF-8"));
			} catch (Exception e) {
				isr = new InputStreamReader(con.getErrorStream(), Charset.forName("UTF-8"));
			}

			System.out.println("con.getResponseCode() == "+con.getResponseCode());
			in = new BufferedReader(isr);
		}

		while ((responseString = in.readLine()) != null) {
			outputString = outputString + responseString;
		}
		in.close();
		logger.info("Response------------------");
		if (outputString != null && outputString.length() > 0) {
			outputString = outputString.replace("&lt;", "<").replace("&quot;", "\"").replace("&gt;", ">");
		}
		logger.info(outputString);
        audit.setDestinationResponse( outputString.toString() );
        audit.setDestinationResponseDate( new Date() );
		return outputString;
	}

	public ResponseEntity<Object> callAxisServiceResponseEntity( ServiceDefinitionDTO serviceDefinitionDto, String transformedString, AuditTrail audit ) throws Exception {
		logger.info("in callAxisService------------------");
		//TODO mask request keys with mask flag
		
		audit.setDestinationRequest(JsonUtil.maskXmlValues(transformedString, serviceDefinitionDto.getReqMapping()));
		audit.setDestinationRequestDate(new Date());
		audit.setUrl(serviceDefinitionDto.getServiceUrl());
		ResponseEntity<Object> responseEntity = null;

		if("Y".equals(serviceDefinitionDto.getSslValidationStatus())) {
			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
			sslCertificateValidation.disableSslVerification();
		}
		// Code to make a webservice HTTP request
		String responseString = "";
		String outputString = "";
		URL url = new URL(serviceDefinitionDto.getServiceUrl());
        logger.info("ServiceUrl -- {}", url);
		URLConnection connection = url.openConnection();
		HttpURLConnection httpConnt = (HttpURLConnection) connection;

		ByteArrayOutputStream bout = new ByteArrayOutputStream();

		byte[] buffer = new byte[transformedString.length()];
		buffer = transformedString.getBytes();
		bout.write(buffer);
		byte[] b = bout.toByteArray();
		String SOAPAction = "";
		httpConnt.setRequestProperty("Content-Type", serviceDefinitionDto.getContentType());
		httpConnt.setRequestProperty("SOAPAction", SOAPAction);
		httpConnt.setRequestMethod("POST");
		httpConnt.setDoOutput(true);
		httpConnt.setDoInput(true);

		OutputStream out = httpConnt.getOutputStream();
		out.write(b);
		out.close();
		InputStreamReader isr=null;
		
		if (100 <= httpConnt.getResponseCode() && httpConnt.getResponseCode() <= 399) {
			isr = new InputStreamReader(httpConnt.getInputStream(), Charset.forName("UTF-8"));
		} else {
			isr = new InputStreamReader(httpConnt.getErrorStream(), Charset.forName("UTF-8"));
		}
		
		logger.info(" ResponseCode == "+httpConnt.getResponseCode());
		BufferedReader in = new BufferedReader(isr);
		while ((responseString = in.readLine()) != null) {
			outputString = outputString + responseString;
		}
		logger.info("Response------------------");
		if(outputString !=null && outputString.length()>0) {
			outputString=outputString.replace("&lt;", "<").replace("&quot;", "\"").replace("&gt;", ">");
		}
		logger.info(outputString);
        
        audit.setDestinationResponse( outputString.toString() );
        audit.setDestinationResponseDate( new Date() );
        HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", serviceDefinitionDto.getContentType());
		responseEntity =  new ResponseEntity<Object> (outputString, headers, HttpStatus.valueOf(httpConnt.getResponseCode()));
		return responseEntity;	
	}

	public ResponseEntity<Object> callAxisService_HttpsResponseEntity(ServiceDefinitionDTO serviceDefinitionDto, String transformedString, AuditTrail audit ) throws Exception {
		logger.info("in callAxisService_Https------------------");

		ResponseEntity<Object> responseEntity = null;

		//TODO mask request keys with mask flag
		audit.setDestinationRequest(JsonUtil.maskXmlValues(transformedString, serviceDefinitionDto.getReqMapping()));
		audit.setDestinationRequestDate(new Date());
		audit.setUrl(serviceDefinitionDto.getServiceUrl());

		if("Y".equals(serviceDefinitionDto.getSslValidationStatus())) {
			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
			sslCertificateValidation.disableSslVerification();
		}
		// Code to make a webservice HTTP request
		String responseString = "";
		String outputString = "";
		URL url = new URL(serviceDefinitionDto.getServiceUrl());

		HttpsURLConnection con = null;
		
		if("Y".equalsIgnoreCase(serviceDefinitionDto.getProxyEnabledStatus() )) {
			Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(serviceDefinitionDto.getProxyIP(), serviceDefinitionDto.getProxyPort()));
			con = (HttpsURLConnection) url.openConnection(proxy);
			con.setReadTimeout(500000);
			con.setConnectTimeout(500000);
    	} else {
    		con = (HttpsURLConnection) url.openConnection();
    	}
		
		con.setRequestMethod(serviceDefinitionDto.getHttpMethod());
		con.setRequestProperty("Content-Type", serviceDefinitionDto.getContentType());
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
		BufferedReader in = new BufferedReader(isr);
		while ((responseString = in.readLine()) != null) {
			outputString = outputString + responseString;
		}
		logger.info("Response------------------");
		if (outputString != null && outputString.length() > 0) {
			outputString = outputString.replace("&lt;", "<").replace("&quot;", "\"").replace("&gt;", ">");
		}
		logger.info(outputString);
        audit.setDestinationResponse( outputString.toString() );
        audit.setDestinationResponseDate( new Date() );
        
        HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", serviceDefinitionDto.getContentType());
		responseEntity =  new ResponseEntity<Object> (outputString, headers, HttpStatus.valueOf(con.getResponseCode()));
		return responseEntity;
	}

	public ResponseEntity<Object> callHttpURLConnectionResponseEntity(ServiceDefinitionDTO serviceDefinitionDto, String transformedString, AuditTrail audit ) throws Exception {
		logger.info("in callHttpURLConnection------------------");
		//TODO mask request keys with mask flag
		if(serviceDefinitionDto.getReqMapping()!=null && serviceDefinitionDto.getReqMapping().length()>0) {
			audit.setDestinationRequest(JsonUtil.maskXmlValues(transformedString, serviceDefinitionDto.getReqMapping()));
		} else {
			audit.setDestinationRequest(transformedString);
		}
		audit.setDestinationRequestDate(new Date());
		audit.setUrl(serviceDefinitionDto.getServiceUrl());
		
		ResponseEntity<Object> responseEntity = null;
		
		if("Y".equals(serviceDefinitionDto.getSslValidationStatus())) {
			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
			sslCertificateValidation.disableSslVerification();
		}
		// Code to make a webservice HTTP request
		String responseString = "";
		String outputString = "";
		URL url = new URL(serviceDefinitionDto.getServiceUrl());
        logger.info("ServiceUrl = {}, Method = {}, " , serviceDefinitionDto.getServiceUrl(), serviceDefinitionDto.getHttpMethod());
        
		HttpURLConnection con=null;
		if ("Basic".equals(serviceDefinitionDto.getAuthenticationScheme())) {
			Authenticator.setDefault(new Authenticator() {
				@Override
				protected PasswordAuthentication getPasswordAuthentication() {
					return new PasswordAuthentication(serviceDefinitionDto.getUserId(), serviceDefinitionDto.getPassword().toCharArray());
				}
			});
		}

		if("Y".equalsIgnoreCase(serviceDefinitionDto.getProxyEnabledStatus() )) {
			Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(serviceDefinitionDto.getProxyIP(), serviceDefinitionDto.getProxyPort()));
			con = (HttpURLConnection) url.openConnection(proxy);
			con.setReadTimeout(500000);
			con.setConnectTimeout(500000);
    	} else {
    		con = (HttpURLConnection) url.openConnection();
    	}
		BufferedReader in=null;
		if("GET".equalsIgnoreCase(serviceDefinitionDto.getHttpMethod())) {
			con.setRequestProperty("Content-Type", serviceDefinitionDto.getContentType());
			in = new BufferedReader(new InputStreamReader(con.getInputStream()));
		} else {
			con.setRequestMethod(serviceDefinitionDto.getHttpMethod());
			con.setRequestProperty("Content-Type", serviceDefinitionDto.getContentType());
			if ("Y".equals(getSOAPActionStatus(serviceDefinitionDto.getPrePostSetdata(), "Set_SOAPAction"))) {
				String soapActionValue = getSOAPActionValue(serviceDefinitionDto.getPrePostSetdata(), "Set_SOAPAction");
				con.setRequestProperty("SOAPAction", soapActionValue);
			}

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
		}

		while ((responseString = in.readLine()) != null) {
			outputString = outputString + responseString;
		}
		in.close();
		logger.info("Response------------------");
		if (outputString != null && outputString.length() > 0) {
			Pattern pattern = Pattern.compile("\"([^\"]*)\"", Pattern.MULTILINE );
			Matcher matcher = pattern.matcher(outputString);
			while (matcher.find()) {
				String key = matcher.group(0);
				String value = matcher.group(1);
				if (!(value.contains("http"))) {
					outputString = outputString.replace(key, " " + value + " ");
				}
			}
			outputString = outputString.replace("&lt;", "<").replace("&quot;", "\"").replace("&gt;", ">");
		} else {
			outputString="";
		}
		logger.info(outputString);
        audit.setDestinationResponse( outputString.toString() );
        audit.setDestinationResponseDate( new Date() );
        HttpHeaders headers = new HttpHeaders();
		headers.set("Content-Type", serviceDefinitionDto.getContentType());
		responseEntity =  new ResponseEntity<Object> (outputString, headers, HttpStatus.valueOf(con.getResponseCode()));
		return responseEntity;
	}
	
	public String execute( ServiceDefinitionDTO serviceDefinitionDto, String transformedString, AuditTrail audit  ) throws Exception
    {
		
		audit.setDestinationRequest(transformedString);
		audit.setDestinationRequestDate(new Date());
		audit.setUrl( serviceDefinitionDto.getServiceUrl() );
	        
        String response = null;
        try
        {
        	if("Y".equals(serviceDefinitionDto.getSslValidationStatus())) {
    			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
    			sslCertificateValidation.disableSslVerification();
    		}
            if ( serviceDefinitionDto != null )
            {
                Map< String, Object > headers = new HashMap<>();
                headers.put( "Content-Type", serviceDefinitionDto.getContentType() );
                System.out.println( "getServiceUrl == " + serviceDefinitionDto.getServiceUrl() +" getHttpMethod== " + serviceDefinitionDto.getHttpMethod() );
                
                FeignClientProxy feignClientProxy = Feign.builder()
                        //.client( feignClient )
                        .errorDecoder( new CustomErrorDecoder() )
                        .target( FeignClientProxy.class, serviceDefinitionDto.getServiceUrl() );

                response = feignClientProxy.post( headers, transformedString );

                audit.setDestinationResponse( response.toString() );
                audit.setDestinationResponseDate( new Date() );
            }
        }
        catch ( Exception e )
        {
            logger.error( "Exception in destination service. Reason -", e );
            throw new Exception( e );
        }

        return response;
    }
    

    @Bean
    public Client feignClient() {
        return new Client.Default(getSSLSocketFactory(), new NoopHostnameVerifier());
    }

    private SSLSocketFactory getSSLSocketFactory() {
        try {
            SSLContext sslContext = SSLContexts.custom().loadTrustMaterial(null, new TrustSelfSignedStrategy()).build();
            return sslContext.getSocketFactory();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static class NullX509TrustManager implements X509TrustManager {

        public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            System.out.println();
        }

        public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            System.out.println();
        }

        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    }

    private static class NullHostnameVerifier implements HostnameVerifier {

        public boolean verify(String hostname, SSLSession session) {
            return true;
        }
    }

    static class JsontoXmlClientError extends RuntimeException {  // 4
        private String message; // parsed from json

        @Override
        public String getMessage() {
            return message;
        }
    }

    static class JsontoXmlClientErrorDecoder implements ErrorDecoder {   // 4

        final Decoder decoder;
        final ErrorDecoder defaultDecoder = new ErrorDecoder.Default();

        JsontoXmlClientErrorDecoder(Decoder decoder) {
            this.decoder = decoder;
        }

        @Override
        public Exception decode(String methodKey, Response response) {
            try {
                System.out.println("response 1" + response);
                System.out.println("response to string " + response.toString());
                System.out.println("response resond" + response.reason());
                System.out.println("response request" + response.request());
                return (Exception) decoder.decode(response, JsontoXmlClientError.class);
            } catch (IOException fallbackToDefault) {
                return defaultDecoder.decode(methodKey, response);
            }
        }
    }
    
    private String getSOAPActionStatus(String prePostSetdata, String type) {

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

	private String getSOAPActionValue(String prePostSetdata, String type) {

		JSONParser jsonParser = new JSONParser();
		String resp = "";
		try {

			if (StringUtils.isNoneBlank(prePostSetdata, type)) {
				JSONArray prePostjson = (JSONArray) jsonParser.parse(prePostSetdata);
				if (prePostjson != null) {

					for (Object info : prePostjson) {
						JSONObject json = (JSONObject) info;
						if (json.containsValue(type)) {
							if (json.get("value") != null) {
								resp = json.get("value").toString();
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

}
