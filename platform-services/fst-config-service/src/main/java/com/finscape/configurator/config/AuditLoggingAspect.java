/*******************************************************************************
 * Copyright (c) 2021 Finscape Technologies.
 * All rights reserved. 
 * 
 * No part of this work may be reproduced, stored in a retrieval system, adopted
 * or transmitted in any form or by any means,electronic,mechanical,photographic,
 * graphic,optic recording or otherwise, translated in any language without the 
 * prior written permission of Finscape Technologies.
 * 
 *******************************************************************************/

package com.finscape.configurator.config;

import java.time.LocalDateTime;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.beans.factory.annotation.Autowired;
import org.codehaus.jettison.json.JSONObject;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finscape.configurator.service.AuditLogService;
import com.finscape.configurator.utils.ApplicationConstants;
import com.finscape.commonlib.model.AuditLogEntity;
import com.finscape.commonlib.model.LoginUserEntity;
import com.finscape.commonlib.repository.LoginUserRepository;

import lombok.extern.log4j.Log4j2;

@Aspect
@Component
@Log4j2
public class AuditLoggingAspect {

	@Autowired
	AuditLogService auditService;

	@Autowired
	LoginUserRepository loginUserRepository;

	@Autowired
	MessageSource messageSource;

	@Pointcut("within(@org.springframework.stereotype.Controller *)")
	public void controller() {
	}

	@Pointcut("within(@org.springframework.web.bind.annotation.RestController *)")
	public void restController() {
	}

	private ObjectMapper mapper = new ObjectMapper();

	@Around("controller() || restController()")
	public Object log(final ProceedingJoinPoint pjp) throws Throwable {

		HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();

		HttpServletResponse response = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getResponse();

		Object requestBody = null;
		Object[] args = pjp.getArgs();
		String url = null;

		AuditLogEntity logEntity = new AuditLogEntity();

		for (Object obj : args) {
			requestBody = obj;
			url = request.getRequestURL().toString();
			if (requestBody != null)
				break;

		}

		logEntity.setUrlDetails(url);
		logEntity.setReqTime(LocalDateTime.now());
		Object value = null;
		String msg = "";
		try {
			value = pjp.proceed();
			logEntity.setRespTime(LocalDateTime.now());

			if (response.getStatus() != 200)
				logEntity.setResponseStatus("FAILED");
			else
				logEntity.setResponseStatus("SUCCESS");

		} catch (Throwable throwable) {
			value = throwable;

			log.error("error in method execution", value);
			logEntity.setRespObject(value.toString());
			logEntity.setRespTime(LocalDateTime.now());
			logEntity.setResponseStatus("FAILED");
			//auditService.saveAuditLogs(logEntity);
			throw throwable;
		} finally {

			boolean audit = true;

			if (request.getRequestURI().contains("swagger") || request.getRequestURI().contains("/v3/api-docs"))
				return value;

			if (requestBody != null && !requestBody.equals("")) {

				String jsonString;
				try {
					jsonString = mapper.writeValueAsString(requestBody);
				} catch (Exception e1) {
					jsonString = "";
				}

				logEntity.setClientName("UserAgent:" + request.getHeader("User-Agent") + "Remote Address:"+ request.getHeader("x-forwarded-for"));

				logEntity.setReqObject(jsonString);

				String requestId = null;
				String userName = null;
				LoginUserEntity loginUserEntity = new LoginUserEntity();
				JSONObject json = new JSONObject();
				try {
					json = new JSONObject(jsonString);
				} catch (Exception e) {
					try {
						String a = jsonString.replace("\\", "");
						a = a.substring(1, a.length() - 1);
						json = new JSONObject(a);
					} catch (Exception e2) {
						json = new JSONObject();
						audit = false;
					}
				}

				if (audit) {
					if (jsonString.contains("userId")) {
						if (json.getString("userId") != null) {
							logEntity.setUserId(jsonString.contains("userId") ? Integer.valueOf(json.getString("userId")) : 0);
						}
					}

					if (jsonString.contains("requestId")) {
						requestId = json.getString("requestId");
						logEntity.setResquestId(requestId);

						if (requestId != null) {
							if (requestId.equalsIgnoreCase("LOGIN")) {
								if (jsonString.contains("userName")) {
									userName = json.getString("userName");
								}
								loginUserEntity = loginUserRepository.findByUserNameAndEnabledAndAuthorizedStatus(userName, (short) 1, ApplicationConstants.AUTH_STATUS);
								if(loginUserEntity!=null && loginUserEntity.getId() > 0) {
									logEntity.setUserId(loginUserEntity.getId());
								}
							}
						}
					}

					logEntity.setIpAddress(jsonString.contains("ipAddress") ? json.getString("ipAddress") : request.getRemoteAddr());

					if (value != null && !request.getRequestURI().equals("/error")) {
						try {
							logEntity.setRespObject(mapper.writeValueAsString(value));
						} catch (Exception e) {
							log.error("error in method execution", e);
						}
					}
				}
				if (requestId != null && requestId.length() > 0) {
					//auditService.saveAuditLogs(logEntity);
				}
			}
		}
		return value;
	}

}
