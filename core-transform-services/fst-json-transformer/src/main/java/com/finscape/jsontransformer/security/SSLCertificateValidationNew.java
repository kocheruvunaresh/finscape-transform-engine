package com.finscape.jsontransformer.security;

import javax.net.ssl.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import javax.net.ssl.X509ExtendedTrustManager;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManager;
import java.net.Socket;

@Component
public class SSLCertificateValidationNew {
	
	//this is using for  ignoring the SSL certificates in BCB
	Logger logger = LoggerFactory.getLogger(SSLCertificateValidation.class);

	public static void disable() {
		// logger.info("***InternetBank(SSLCertificateValidation).disable****");
		try {
			SSLContext sslc = SSLContext.getInstance("TLS");
			TrustManager[] trustAllCerts = new TrustManager[] { new X509ExtendedTrustManager() {

				@Override
				public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
					System.out.println("Check Client Trusted");
				}

				@Override
				public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
					
					System.out.println("Check Server Trusted");
				}

				@Override
				public X509Certificate[] getAcceptedIssuers() {
					
					System.out.println("getAcceptedIssuers");
					return null;
				}

				@Override
				public void checkClientTrusted(X509Certificate[] chain, String authType, Socket socket)
						throws CertificateException {
					System.out.println("checkClientTrusted");

				}

				@Override
				public void checkClientTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
						throws CertificateException {
					// TODO Auto-generated method stub

				}

				@Override
				public void checkServerTrusted(X509Certificate[] chain, String authType, Socket socket)
						throws CertificateException {
					// TODO Auto-generated method stub

				}

				@Override
				public void checkServerTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
						throws CertificateException {
					// TODO Auto-generated method stub

				}
			} };
			sslc.init(null, trustAllCerts, null);
			HttpsURLConnection.setDefaultSSLSocketFactory(sslc.getSocketFactory());
			HttpsURLConnection.setDefaultHostnameVerifier(new NullHostnameVerifier());
		} catch(Exception e) {
			// logger.error("***InternetBank(SSLCertificateValidation).disable error****");
			e.printStackTrace();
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

}
