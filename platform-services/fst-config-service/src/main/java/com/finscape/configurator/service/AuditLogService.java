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
package com.finscape.configurator.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finscape.commonlib.model.AuditLogEntity;
import com.finscape.commonlib.repository.AuditLogRepository;



/******************************************************************************/
/**
 * Service class to store audit log in DB
 *
 */
@Service
public class AuditLogService {

	@Autowired
	private AuditLogRepository auditLogRepo;

	public void saveAuditLogs(AuditLogEntity auditLogEntity) {
		auditLogRepo.save(auditLogEntity);
	}
}