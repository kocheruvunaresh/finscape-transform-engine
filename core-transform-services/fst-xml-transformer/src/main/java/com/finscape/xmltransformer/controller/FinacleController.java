package com.finscape.xmltransformer.controller;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;

import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.client5.http.ssl.TrustSelfSignedStrategy;
import org.apache.hc.core5.ssl.SSLContexts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.finscape.xmltransformer.exception.CustomErrorDecoder;
import com.finscape.xmltransformer.service.SSLCertificateValidation;
import com.finscape.xmltransformer.utils.FeignClientProxy;
import com.finscape.xmltransformer.utils.TemplateManager;

import feign.Client;
import feign.Feign;

//@RestController
//@RequestMapping("/finacle")
public class FinacleController {

	Logger logger = LoggerFactory.getLogger(FinacleController.class);

	//@Autowired
    //JsonXmlService jsonXmlService;

   // @Autowired
   // ServiceDefinitionRepository serviceDefinitionRepository;

   // @Autowired
   // JsonToXMLRepository jsonMappingRepository;
    
   // @Autowired
   // ServiceLogRepository serviceLogRepository;

   //@Autowired
    //Environment env;

    @PostMapping(value = "/finacle", produces = MediaType.APPLICATION_XML_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody
    String merchantLookupJson(@RequestBody String request) {
        String response = null;
        TemplateManager templateManager = new TemplateManager();

        try {
            System.out.println("Input jason" + request);
            logger.info("Input jason" + request);
            Object srcRequestObj = null;

            String input = new String(Files.readAllBytes(Paths.get("src/main/resources/request.txt")));

            ObjectMapper xmlMapper = new XmlMapper();
            String tree = xmlMapper.writeValueAsString(srcRequestObj);
            tree =input;//  tree.replaceAll(replaceHeadBeginString, "").replaceAll(replaceHeadCloseString, "");
//            String configurator_templatepath = env.getProperty("configurator_templatepath");
  //          Map<String, Object> data = new HashMap<>();

    //        String output = templateManager.processTemplate(configurator_templatepath,"MerchantLookup_Destination_Request.ftl", data);
      //      System.out.println(output);
            
            System.out.println("String updated -- " + tree);

            Map<String, Object> headers = new HashMap<>();
            
            //String url="http://13.126.236.47:9000/";
            //String url="https://everest.ad.everest.com:61200/FISERVLET/fihttp";
            String url="http://10.253.1.41:7001/FCUBSCustomerService/FCUBSCustomerService";           	
            //headers.put("Content-Type", "application/xml");
            headers.put("Content-Type", "text/xml");

            FeignClientProxy feignClientProxy = Feign.builder()
                    .client(feignClient())
                    .target(FeignClientProxy.class, url);

            String paytmMerchantsLookUpResponse1 = feignClientProxy.post(headers,tree);
            System.out.println("------------------" + paytmMerchantsLookUpResponse1);
            response=paytmMerchantsLookUpResponse1;

        } catch (Exception e) {
            e.printStackTrace();
        }
        return response;

    }

    @PostMapping(value = "/flexcube", produces = MediaType.APPLICATION_XML_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody
    String flexcube(@RequestBody String request) {
        String response = null;
        TemplateManager templateManager = new TemplateManager();

        try {
            System.out.println("Input jason" + request);
            logger.info("Input jason" + request);
            Object srcRequestObj = null;

            String input = new String(Files.readAllBytes(Paths.get("src/main/resources/request2.txt")));

            ObjectMapper xmlMapper = new XmlMapper();
            String tree = xmlMapper.writeValueAsString(srcRequestObj);
            tree =input;//  tree.replaceAll(replaceHeadBeginString, "").replaceAll(replaceHeadCloseString, "");
//            String configurator_templatepath = env.getProperty("configurator_templatepath");
  //          Map<String, Object> data = new HashMap<>();

    //        String output = templateManager.processTemplate(configurator_templatepath,"MerchantLookup_Destination_Request.ftl", data);
      //      System.out.println(output);
            
            System.out.println("String updated -- ");
            System.out.println(tree);

            Map<String, Object> headers = new HashMap<>();
            
            //String url="http://13.126.236.47:9000/";
            //String url="https://everest.ad.everest.com:61200/FISERVLET/fihttp";
            String url="http://uat.mcadigitalmedia.com/VendorSelfCare/SelfCareService.svc";           	
            //headers.put("Content-Type", "application/xml");
            headers.put("Content-Type", "text/xml");

            //String kk=getVouchersWithUnits(tree, url);
            FeignClientProxy feignClientProxy = Feign.builder()
                    .client(feignClient())                    
                    .errorDecoder(new CustomErrorDecoder())
                    .target(FeignClientProxy.class, url);

            response = feignClientProxy.post(headers,tree);
            System.out.println("Response--------------------" + response);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return response;
    }

    @PostMapping(value = "/exim", produces = MediaType.APPLICATION_XML_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody String exim() {
        String response = null;

        try {
            String tree = new String(Files.readAllBytes(Paths.get("src/main/resources/exim.txt")));
            System.out.println("String updated -- ");
            
            String url="http://10.229.1.189:9090/DEVCHNIF/services/DCWebService";     
            System.out.println(tree);

            System.out.println("url -- "+url);
            
            Map<String, Object> headers = new HashMap<>();
            headers.put("Content-Type", "text/xml");

            FeignClientProxy feignClientProxy = Feign.builder()
                    .client(feignClient())                    
                    .errorDecoder(new CustomErrorDecoder())
                    .target(FeignClientProxy.class, url);

            //response = feignClientProxy.post(headers, tree);
            response=callAxisService(tree, url);
            System.out.println("Response --------------------" + response);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return response;
    }

    @PostMapping(value = "/cgrate", produces = MediaType.APPLICATION_XML_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody String cgrate(@RequestBody String request) {
        String response = null;

        try {
            System.out.println("Input jason" + request);
            logger.info("Input jason" + request);
            Object srcRequestObj = null;

            String input = new String(Files.readAllBytes(Paths.get("src/main/resources/cgrate.txt")));

            ObjectMapper xmlMapper = new XmlMapper();
            String tree = xmlMapper.writeValueAsString(srcRequestObj);
            tree =input;//  tree.replaceAll(replaceHeadBeginString, "").replaceAll(replaceHeadCloseString, "");
            
            System.out.println("String updated -- ");
            System.out.println(tree);

            Map<String, Object> headers = new HashMap<>();
            String url="http://213.193.34.196:55555/Konik/KonikWs";           	
            //headers.put("Content-Type", "application/xml");
            headers.put("Content-Type", "text/xml");
            FeignClientProxy feignClientProxy = Feign.builder()
                    .client(feignClient())                    
                    .errorDecoder(new CustomErrorDecoder())
                    .target(FeignClientProxy.class, url);

            //response=getVouchersWithUnits(tree, url);
            response = feignClientProxy.post(headers, tree);
            System.out.println("Response --------------------" + response);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return response;
    }

    //@Bean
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

	public String exim(String xmlInput, String xmlurl) {
		
		URL url = null;
	    URLConnection connection = null;
	    HttpURLConnection httpConn = null;
	    String responseString = null;
	    String outputString = "";
	    ByteArrayOutputStream bout = null;
	    OutputStream out = null;
	    InputStreamReader isr = null;
	    BufferedReader in = null;
	    try
	    {
		
			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
			sslCertificateValidation.disableSslVerification();
	    	url = new URL(xmlurl);
	        connection = url.openConnection();
	        httpConn = (HttpURLConnection) connection;
	        bout = new ByteArrayOutputStream();
	        byte[] buffer = new byte[xmlInput.length()];
	        buffer = xmlInput.getBytes();
	        bout.write(buffer);
	        byte[] b = bout.toByteArray();
	        httpConn.setRequestProperty("Content-Length", String.valueOf(b.length));
	        httpConn.setRequestProperty("Content-Type", "text/xml; charset=utf-8");
	        httpConn.setRequestMethod("POST");
	        httpConn.setDoOutput(true);
	        httpConn.setDoInput(true);
	        out = httpConn.getOutputStream();
	        out.write(b);
	        out.close();
	        // Read the response and write it to standard out.
	        isr = new InputStreamReader(httpConn.getInputStream());
	        in = new BufferedReader(isr);
	        while ((responseString = in.readLine()) != null) 
	        {
	            outputString = outputString + responseString;
	        }
	        System.out.println("utString -- "+outputString);
	    } 
	    catch (Exception e) 
	    {
	        e.printStackTrace();
	    }
	    return outputString;
	}

    @PostMapping(value = "/generateReport", produces = MediaType.APPLICATION_XML_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody String generateReport(@RequestBody String request) {
        String response = null;

        try {
            System.out.println("Input jason" + request);
            logger.info("Input jason" + request);
            Object srcRequestObj = null;

            String input = new String(Files.readAllBytes(Paths.get("src/main/resources/generateReport.txt")));

            ObjectMapper xmlMapper = new XmlMapper();
            String tree = xmlMapper.writeValueAsString(srcRequestObj);
            tree =input;//  tree.replaceAll(replaceHeadBeginString, "").replaceAll(replaceHeadCloseString, "");
            
            System.out.println("String updated -- ");
            System.out.println(tree);

            Map<String, Object> headers = new HashMap<>();
            String url="http://10.255.255.34:9704/xmlpserver/services/PublicReportService";           	
            headers.put("Content-Type", "text/xml");
            FeignClientProxy feignClientProxy = Feign.builder()
                    .client(feignClient())                    
                    .errorDecoder(new CustomErrorDecoder())
                    .target(FeignClientProxy.class, url);

            response=callAxisService(tree, url);
            //response = feignClientProxy.post(headers, tree);
            System.out.println("Response Exim --------------------" + response);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return response;
    }


	public String getVouchersWithUnits(String xmlInput, String xmlurl) {
		
		URL url = null;
	    URLConnection connection = null;
	    HttpURLConnection httpConn = null;
	    String responseString = null;
	    String outputString = "";
	    ByteArrayOutputStream bout = null;
	    OutputStream out = null;
	    InputStreamReader isr = null;
	    BufferedReader in = null;
	    try
	    {
			SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
			sslCertificateValidation.disableSslVerification();
		
			url = new URL(xmlurl);
	        connection = url.openConnection();
	        httpConn = (HttpURLConnection) connection;
	        bout = new ByteArrayOutputStream();
	        System.out.println("xmlInput -- "+xmlInput);
	        
	        byte[] buffer = new byte[xmlInput.length()];
	        buffer = xmlInput.getBytes();
	        bout.write(buffer);
	        byte[] b = bout.toByteArray();
	        httpConn.setRequestProperty("Content-Length", String.valueOf(b.length));
	        httpConn.setRequestProperty("Content-Type", "text/xml; charset=utf-8");
	        httpConn.setRequestMethod("POST");
	        httpConn.setDoOutput(true);
	        httpConn.setDoInput(true);
	        out = httpConn.getOutputStream();
	        out.write(b);
	        out.close();
	        // Read the response and write it to standard out.
	        isr = new InputStreamReader(httpConn.getInputStream());
	        in = new BufferedReader(isr);
	        while ((responseString = in.readLine()) != null) 
	        {
	            outputString = outputString + responseString;
	        }
	        System.out.println("utString -- "+outputString);
	    } 
	    catch (Exception e) 
	    {
	        e.printStackTrace();
	    }
	    return outputString;
	}
	
	public String callAxisService(String reqxml, String wsEndPoint) throws Exception {
		SSLCertificateValidation sslCertificateValidation=new SSLCertificateValidation();
		sslCertificateValidation.disableSslVerification();
		// Code to make a webservice HTTP request
		String responseString = "";
		String outputString = "";
		URL url = new URL(wsEndPoint);
		URLConnection connection = url.openConnection();
		HttpURLConnection httpConnt = (HttpURLConnection) connection;

		ByteArrayOutputStream bout = new ByteArrayOutputStream();

		byte[] buffer = new byte[reqxml.length()];
		buffer = reqxml.getBytes();
		bout.write(buffer);
		byte[] b = bout.toByteArray();
		String SOAPAction = "";
		httpConnt.setRequestProperty("Content-Type", "text/xml; charset=utf-8");
		httpConnt.setRequestProperty("SOAPAction", SOAPAction);
		httpConnt.setRequestMethod("POST");
		httpConnt.setDoOutput(true);
		httpConnt.setDoInput(true);

		OutputStream out = httpConnt.getOutputStream();
		out.write(b);
		out.close();
		InputStreamReader isr = new InputStreamReader(httpConnt.getInputStream(), Charset.forName("UTF-8"));
		BufferedReader in = new BufferedReader(isr);
		while ((responseString = in.readLine()) != null) {
			outputString = outputString + responseString;
		}
		return outputString;
	}
	
}

