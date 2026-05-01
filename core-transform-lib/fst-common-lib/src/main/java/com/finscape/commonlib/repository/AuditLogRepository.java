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
package com.finscape.commonlib.repository;

import jakarta.transaction.Transactional;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.model.AuditLogEntity;


/******************************************************************************/
/**
 * CRUD Repository for AuditLogEntity
 *
 */
@Repository
@Transactional
public interface AuditLogRepository extends CrudRepository<AuditLogEntity, Integer> {

}
