package com.finscape.jsontransformer.audit.service;

import org.springframework.stereotype.Service;

import com.finscape.commonlib.model.AuditTrail;

@Service
public interface AuditService
{
    public void saveAudit( AuditTrail audit );
}
