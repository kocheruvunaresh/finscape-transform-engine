package com.finscape.xmltransformer.utils;

import java.util.Map;

import org.springframework.web.bind.annotation.RequestBody;

import feign.HeaderMap;
import feign.Headers;
import feign.RequestLine;

public interface FeignClientProxy {

     //@RequestMapping(method = RequestMethod.POST, value = "merchantJson",consumes = "application/xml",produces = "application/xml")
    // String MerchCustlookup(@RequestHeader("Authorization") String header, @RequestBody String xml);

    @RequestLine("POST ")
    @Headers("Content-Type: application/xml")
    String merchCustlookup(@RequestBody String xml);
    //@RequestLine("POST /merchantJson")
    //@RequestLine("POST ")
   // @Headers("Content-Type: application/xml")
    //String merchCustlookup(@RequestBody String xml);

    @RequestLine("POST ")
   // @Headers("Content-Type: application/xml")
    String post(@HeaderMap Map<String, Object> headers, @RequestBody String xml);

    @RequestLine("PUT ")
        // @Headers("Content-Type: application/xml")
    String put(@HeaderMap Map<String, Object> headers, @RequestBody String xml);


}
