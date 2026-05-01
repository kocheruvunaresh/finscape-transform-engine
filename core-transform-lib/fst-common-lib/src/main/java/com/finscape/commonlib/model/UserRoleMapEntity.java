package com.finscape.commonlib.model;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Data;

@Entity
@Data
@Table(name = "CBS_APIMGR_USER_ROLE_MAP")
public class UserRoleMapEntity implements Serializable{

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy=GenerationType.SEQUENCE, generator = "user_role_map_sequence")
	@SequenceGenerator(name = "user_role_map_sequence", sequenceName = "USER_ROLE_MAP_SEQ", allocationSize = 1)
	private long userRoleId;
	
	@JsonIgnore
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumns({ @JoinColumn(name = "user_id", referencedColumnName = "id"),
			@JoinColumn(name = "user_version_no", referencedColumnName = "version_no") })
	
	private LoginUserEntity urmap;
	
	private long roleId;
	
	@Column(name = "user_id", insertable = false, updatable = false)
	private Integer userId;
	
	@Column(name = "user_version_no", insertable = false, updatable = false)
	private Integer userVersionNo;


}