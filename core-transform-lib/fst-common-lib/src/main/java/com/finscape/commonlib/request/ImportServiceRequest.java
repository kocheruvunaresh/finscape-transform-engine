package com.finscape.commonlib.request;

import org.springframework.web.multipart.MultipartFile;


import lombok.EqualsAndHashCode;


@EqualsAndHashCode(callSuper = false)
public class ImportServiceRequest extends BaseReq{

	private MultipartFile importServiceFile;

	public MultipartFile getImportServiceFile() {
		return importServiceFile;
	}

	public void setImportServiceFile(MultipartFile importServiceFile) {
		this.importServiceFile = importServiceFile;
	}

	
	
}