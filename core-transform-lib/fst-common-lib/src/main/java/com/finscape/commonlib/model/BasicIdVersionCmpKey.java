package com.finscape.commonlib.model;

import java.io.Serializable;
import jakarta.persistence.Column;
import lombok.Data;

@Data
public class BasicIdVersionCmpKey implements Serializable {

	private static final long serialVersionUID = 1L;

	@Column(name = "user_id")
	private Long userId;

	@Column(name = "version_no")
	private Integer versionNo;
}
