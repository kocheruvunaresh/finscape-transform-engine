
package com.tek.esb.dto.res;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.HashMap;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({
    "tekesbrefno",
    "hostrefno",
    "status",
    "username",
    "errList"
})
public class TekHeader {

    @JsonProperty("tekesbrefno")
    private String tekesbrefno;
    @JsonProperty("hostrefno")
    private Object hostrefno;
    @JsonProperty("status")
    private String status;
    @JsonProperty("username")
    private String username;
    
    @JsonProperty("errList")
    private Map<String, String> errList = new HashMap<String, String>();

    @JsonProperty("tekesbrefno")
    public String getTekesbrefno() {
        return tekesbrefno;
    }

    @JsonProperty("tekesbrefno")
    public void setTekesbrefno(String tekesbrefno) {
        this.tekesbrefno = tekesbrefno;
    }

    @JsonProperty("hostrefno")
    public Object getHostrefno() {
        return hostrefno;
    }

    @JsonProperty("hostrefno")
    public void setHostrefno(Object hostrefno) {
        this.hostrefno = hostrefno;
    }

    @JsonProperty("status")
    public String getStatus() {
        return status;
    }

    @JsonProperty("status")
    public void setStatus(String status) {
        this.status = status;
    }

    @JsonProperty("username")
    public String getUsername() {
        return username;
    }

    @JsonProperty("username")
    public void setUsername(String username) {
        this.username = username;
    }

    @JsonProperty("errList")
    public Map<String, String> getErrList() {
        return errList;
    }

    @JsonProperty("errList")
    public void setErrList(Map<String, String> errList) {
        this.errList = errList;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(TekHeader.class.getName()).append('@').append(Integer.toHexString(System.identityHashCode(this))).append('[');
        sb.append("tekesbrefno");
        sb.append('=');
        sb.append(((this.tekesbrefno == null)?"<null>":this.tekesbrefno));
        sb.append(',');
        sb.append("hostrefno");
        sb.append('=');
        sb.append(((this.hostrefno == null)?"<null>":this.hostrefno));
        sb.append(',');
        sb.append("status");
        sb.append('=');
        sb.append(((this.status == null)?"<null>":this.status));
        sb.append(',');
        sb.append("username");
        sb.append('=');
        sb.append(((this.username == null)?"<null>":this.username));
        sb.append(',');
        sb.append("errList");
        sb.append('=');
        sb.append(((this.errList == null)?"<null>":this.errList));
        sb.append(',');
        if (sb.charAt((sb.length()- 1)) == ',') {
            sb.setCharAt((sb.length()- 1), ']');
        } else {
            sb.append(']');
        }
        return sb.toString();
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = ((result* 31)+((this.tekesbrefno == null)? 0 :this.tekesbrefno.hashCode()));
        result = ((result* 31)+((this.hostrefno == null)? 0 :this.hostrefno.hashCode()));
        result = ((result* 31)+((this.errList == null)? 0 :this.errList.hashCode()));
        result = ((result* 31)+((this.status == null)? 0 :this.status.hashCode()));
        result = ((result* 31)+((this.username == null)? 0 :this.username.hashCode()));
        return result;
    }

    @Override
    public boolean equals(Object other) {
        if (other == this) {
            return true;
        }
        if ((other instanceof TekHeader) == false) {
            return false;
        }
        TekHeader rhs = ((TekHeader) other);
        return ((((((((this.tekesbrefno == rhs.tekesbrefno)||((this.tekesbrefno!= null)&&this.tekesbrefno.equals(rhs.tekesbrefno))))&&((this.hostrefno == rhs.hostrefno)||((this.hostrefno!= null)&&this.hostrefno.equals(rhs.hostrefno))))&&((this.errList == rhs.errList)||((this.errList!= null)&&this.errList.equals(rhs.errList)))))&&((this.status == rhs.status)||((this.status!= null)&&this.status.equals(rhs.status))))&&((this.username == rhs.username)||((this.username!= null)&&this.username.equals(rhs.username))));
    }

}
