package com.finscape.commonlib.model;

import java.io.Serializable;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Data;

@Data
@Table(name="CBS_APIMGR_ROLE")
@Entity
public class RoleEntity implements Serializable{
	
	private static final long serialVersionUID = 1L;

	@Id
	private long roleId;
	
	private String versionNo;
	
	private String activeStatus;
	
	private String roleName;
	
	private String roleDesc;
	
	

}
