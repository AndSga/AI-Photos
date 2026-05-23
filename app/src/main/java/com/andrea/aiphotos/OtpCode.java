package com.andrea.aiphotos;

public class OtpCode {
    private String email;
    private String otpCode;
    private long timestamp;

    public OtpCode(){}

    public OtpCode(String email, String code, long ts) {
        this.email = email;
        this.otpCode = code;
        this.timestamp = ts;
    }
    public void setCode(String code){this.otpCode = code;}
    public String getCode(){return this.otpCode;}

    public void setEmail(String email){this.email = email;}
    public String getEmail(){return this.email;}

    public void setTimestamp(long timestamp){this.timestamp = timestamp;}
    public long getTimestamp(){return this.timestamp;}
}
