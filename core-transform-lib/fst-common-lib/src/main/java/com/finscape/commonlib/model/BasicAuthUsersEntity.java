package com.finscape.commonlib.model;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import com.fasterxml.jackson.annotation.JsonManagedReference;

import lombok.Data;

@Entity
@Data
@Table(name = "basicauth_users")
@IdClass(BasicIdVersionCmpKey.class)
public class BasicAuthUsersEntity {

	@Id
	@Column(name = "user_id")
	private long userId;

	@Column(name = "username")
	private String username;

	@Column(name = "email_id")
	private String emailId;

	@Column(name = "mobile_no")
	private String mobileNo;

	@Column(name = "pwd")
	private String pwd;

	@Column(name = "disabled")
	private boolean disabled;

	@Column(name = "account_expired")
	private boolean accountExpired;

	@Column(name = "account_locked")
	private boolean accountLocked;

	@Column(name = "credentials_expired")
	private boolean credentialsExpired;

	@Column(name = "raw_password")
	private String rawPassword;

	@Column(name = "userdtls")
	private String userdtls;

	@Column(name = "ip_whitelist_flag")
	private String ipWhitelistFlag;

	@Column(name = "admin_flag")
	private String adminFlag;

	@CreatedDate
	@Column(name = "created_date")
	private Date createdDate;

	@CreatedBy
	@Column(name = "created_by")
	private Integer createdBy;

	@LastModifiedDate
	@Column(name = "updated_date")
	private Date updatedDate;

	@LastModifiedBy
	@Column(name = "modified_by")
	private Integer modifiedBy;

	@Column(name = "version_no")
	private Integer versionNo;

	@Column(name = "authorized_by")
	private Integer authorizedBy;

	@Column(name = "authorized_date")
	private Date authorizedDate;

	@Column(name = "authorized_status")
	private String authorizedStatus;

	@Column(name = "operation")
	private String operation;

	@OneToMany(mappedBy = "basicAuthUserId", fetch = FetchType.EAGER, cascade = { CascadeType.PERSIST, CascadeType.MERGE }, orphanRemoval = true)
    @JsonManagedReference
	private List<BasicAuthOperation> apiList = new ArrayList<>();
	
}
