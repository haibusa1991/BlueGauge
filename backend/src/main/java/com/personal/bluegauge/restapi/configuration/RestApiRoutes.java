package com.personal.bluegauge.restapi.configuration;

public class RestApiRoutes {

    public static final String API_V1 = "/api/v1";
    public static final String DAMS = API_V1 + "/dams";
    public static final String LATEST_DAM_DATA = DAMS + "/latest-data";
    public static final String HISTORICAL_DAM_DATA = DAMS + "/historical-data";
    public static final String LAST_DATA_UPDATE = DAMS + "/last-update";
}
