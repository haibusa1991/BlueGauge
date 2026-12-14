package com.personal.bluegauge.restapi.errorhandler;

public class ApiErrorCodes {
    public static String ERROR_CODE_LABEL = "errorCode";
    public static String INTERNAL_SERVER_ERROR = "ISE";
    public static String SERVICE_UNAVAILABLE = "SU";
    public static String BAD_REQUEST = "BR";

    // validation error codes
    public static String INPUT_CONSTRAINT_VIOLATION = BAD_REQUEST + "V001";
}
