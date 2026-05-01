package com.finscape.configurator.service;

import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.StringTokenizer;
import jakarta.annotation.PostConstruct;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;
import org.apache.velocity.runtime.RuntimeConstants;
import org.apache.velocity.runtime.resource.loader.ClasspathResourceLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import com.finscape.commonlib.dto.APIAlertDTO;
import com.finscape.commonlib.model.APINotificationMailEntity;
import com.finscape.commonlib.model.LoginUserEntity;

@Component("apiAlertMailSender")
public class MailSender {

	static Logger logger = LoggerFactory.getLogger(MailSender.class);

	@Autowired
	JavaMailSender javaMailSender;

	@Value("${spring.mail.username}")
	private String fromMailId;

	private VelocityEngine velocityEngine;

	@Autowired
	Environment env;

	@Autowired
	private StaticPropertyService staticPropertyService;

	@PostConstruct
	private void init() {
		velocityEngine = new VelocityEngine();
		velocityEngine.setProperty(RuntimeConstants.RESOURCE_LOADER, "classpath");
		velocityEngine.setProperty("classpath.resource.loader.class", ClasspathResourceLoader.class.getName());
	}

	public void sendMail(APINotificationMailEntity apiNotificationMailEntity, List<APIAlertDTO> apiDetailsList) {

		logger.info("******MailSender.sendMail**************");
		try {
			StringWriter writer = new StringWriter();
			Map<String, Object> map = new HashMap<>();
			map.put("apiDetailsList", apiDetailsList);
			VelocityContext context = new VelocityContext(map);
			Template template = velocityEngine.getTemplate(env.getProperty("apiNotifiction.apiAlertTemplate"));
			if (template != null) {
				template.merge(context, writer);
			}

			String emailBody = writer.toString();
			MimeMessage message = javaMailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, true);
			helper.setFrom(fromMailId);

			StringTokenizer toMailIds = new StringTokenizer(apiNotificationMailEntity.getToMailId(), ",");
			while (toMailIds.hasMoreTokens()) {
				helper.setTo(toMailIds.nextToken());
			}

			StringTokenizer ccMailIds = new StringTokenizer(apiNotificationMailEntity.getCcMailId(), ",");
			while (ccMailIds.hasMoreTokens()) {
				helper.addCc(ccMailIds.nextToken());
			}

			helper.setSubject(apiNotificationMailEntity.getSubject());
			helper.setText(emailBody, true);
			javaMailSender.send(message);
			logger.info("Success...!");
		} catch (Exception e) {
			logger.info("MailSender.Fail1: " + e.getMessage());
		}
	}

	public void emailPassword(LoginUserEntity loginUserEntity, String password, String filePath, String subject) {

		try {

			Map<String, String> staticProp = staticPropertyService.findAllStaticProperties();
			Properties properties = new Properties();
			properties.put("mail.smtp.host", staticProp.get("SMTP_HOST"));
			properties.put("mail.smtp.port", staticProp.get("SMTP_PORT"));
			properties.put("mail.smtp.auth", "true");
			properties.put("mail.smtp.starttls.enable", "true");
			if ("Y".equalsIgnoreCase(staticProp.get("PROXY_ENABLED"))) {
				properties.put("mail.smtp.proxy.host", staticProp.get("PROXY_IP"));
				properties.put("mail.smtp.proxy.port", staticProp.get("PROXY_PORT"));
			}

			Session session = Session.getInstance(properties, new Authenticator() {
				protected PasswordAuthentication getPasswordAuthentication() {
					return new PasswordAuthentication(staticProp.get("SENDER_EMAIL"),
							staticProp.get("SENDER_PASSWORD"));
				}
			});

			StringWriter writer = new StringWriter();
			Map<String, Object> map = new HashMap<>();
			map.put("userName", loginUserEntity.getUserName());
			map.put("password", password);
			VelocityContext context = new VelocityContext(map);
			Template template = velocityEngine.getTemplate(filePath);
			if (template != null) {
				template.merge(context, writer);
			}
			String emailBody = writer.toString();
			Message message = new MimeMessage(session);
			message.setFrom(new InternetAddress(staticProp.get("SENDER_EMAIL")));
			message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(loginUserEntity.getEmail()));
			message.setSubject(subject);

			Multipart multipart = new MimeMultipart();
			MimeBodyPart htmlPart = new MimeBodyPart();
			htmlPart.setContent(emailBody, "text/html");
			multipart.addBodyPart(htmlPart);
			message.setContent(multipart);
			Transport.send(message);
			logger.info("Email sent successfully!");
		} catch (Exception e) {
			logger.info("mailNewPassword.Fail : " + e.getMessage());
		}
	}

		public void sendBlockedUserEmail(LoginUserEntity loginUserEntity, String subject, String messageText) {
	    try {
	        MimeMessage message = javaMailSender.createMimeMessage();
	        MimeMessageHelper helper = new MimeMessageHelper(message, true);
	        helper.setFrom(fromMailId);
	        helper.setTo(loginUserEntity.getEmail());
	        helper.setSubject(subject);
	        helper.setText(messageText, true);
	        javaMailSender.send(message);
	        logger.info("Blocked User Email Sent Successfully!");
	    } catch (Exception e) {
	        logger.error("Failed to send Blocked User Email: " + e.getMessage(), e);
	    }
	}
	

}
