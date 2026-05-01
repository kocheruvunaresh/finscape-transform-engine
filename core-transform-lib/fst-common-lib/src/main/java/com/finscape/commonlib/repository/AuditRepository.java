package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.finscape.commonlib.model.AuditTrail;

public interface AuditRepository extends JpaRepository<AuditTrail, String> {
}
