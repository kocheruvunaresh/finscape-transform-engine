package com.finscape.commonlib.model;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "configurator_users")
@IdClass(LoginUserIdVersionCmpKey.class)
public class LoginUserEntity implements Serializable {

	private static final long serialVersionUID = -872604043224193368L;

	@Id
	@Column(name = "id", length = 25)
	private Integer id;

	@Id
	@Column(name = "version_no")
	private Integer versionNo;

	@Column(name = "username", length = 50)
	private String userName;

	@Column(name = "password", length = 1000)
	private String password;

	@Column(name = "email", length = 1000)
	private String email;

	@Column(name = "mobile_no", length = 20)
	private String mobileNo;

	@Column(name = "enabled")
	private short enabled;

	@CreatedDate
	private Date createdDate;

	@CreatedBy
	private Integer createdBy;

	@LastModifiedDate
	private Date updatedDate;

	@LastModifiedBy
	private Integer modifiedBy;

	@Column(name = "current_login_time")
	private Date currentLoginTime;

	@Column(name = "last_login_time")
	private Date lastLoginTime;

	@Column(name = "authorized_by")
	private Integer authorizedBy;

	@Column(name = "authorized_date")
	private Date authorizedDate;

	@Column(name = "authorized_status")
	private String authorizedStatus;

	@Column(name = "operation")
	private String operation;

	@Column(name = "failed_login_count")
	private Integer failedLoginCount;

	@Column(name = "blocked_status")
	private String blockedStatus;
	
	@JsonIgnore
	@OneToMany(mappedBy = "urmap", cascade = CascadeType.ALL)
	private List<UserRoleMapEntity> userRoleMap;

}
