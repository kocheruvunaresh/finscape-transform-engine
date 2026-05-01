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

@Data
@Entity
@Table(name = "ROLE_MENU_MAP")
public class RoleMenuMapEntity implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "CBS_ROLE_MENU_MAP_ID")
	@SequenceGenerator(name = "CBS_ROLE_MENU_MAP_ID", sequenceName = "SEQ_CBS_ROLE_MENU_MAP_ID", initialValue = 1, allocationSize = 1)
	@Column(name = "role_menu_id")
	private long roleMenuId;

	@JsonIgnore
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumns({ @JoinColumn(name = "role_id", referencedColumnName = "role_id"),
			@JoinColumn(name = "version_no", referencedColumnName = "version_no") })

	private UserRole role;

	private long menuId;

	private String opPermission;

	@Column(name = "role_id", insertable = false, updatable = false)
	private long roleId;

	@Column(name = "version_no", insertable = false, updatable = false)
	private long versionNo;

}
