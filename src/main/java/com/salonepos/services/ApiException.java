package com.salonepos.services;
public class ApiException extends RuntimeException {
    private final int statusCode;
    public ApiException(String message, int statusCode) { super(message); this.statusCode = statusCode; }
    public ApiException(String message, Throwable cause) { super(message, cause); this.statusCode = -1; }
    public int statusCode() { return statusCode; }
}
