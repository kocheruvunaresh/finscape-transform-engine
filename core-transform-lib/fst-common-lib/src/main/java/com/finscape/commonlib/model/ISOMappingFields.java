package com.finscape.commonlib.model;

//@Entity
//@Table(name="iso_mapping_fields")
public class ISOMappingFields {

//    @Id
  //  @Column(name="id")
    private String fieldId;

    //@Column(name="field_name")
    private String fieldName;

    //@Column(name="iso_field_name")
    private String isoFieldName;

    //@Column(name="sub_field_flag")
    private String subFieldFlag;

	public String getFieldId() {
		return fieldId;
	}

	public void setFieldId(String fieldId) {
		this.fieldId = fieldId;
	}

	public String getFieldName() {
		return fieldName;
	}

	public void setFieldName(String fieldName) {
		this.fieldName = fieldName;
	}

	public String getIsoFieldName() {
		return isoFieldName;
	}

	public void setIsoFieldName(String isoFieldName) {
		this.isoFieldName = isoFieldName;
	}

	public String getSubFieldFlag() {
		return subFieldFlag;
	}

	public void setSubFieldFlag(String subFieldFlag) {
		this.subFieldFlag = subFieldFlag;
	}

    
    
    
    
}