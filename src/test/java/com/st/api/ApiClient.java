package com.st.api;

import com.st.core.ConfigManager;
import io.restassured.RestAssured;
import io.restassured.http.Cookies;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

public class ApiClient {

    private final String baseUrl;

    public ApiClient() {
        this.baseUrl = ConfigManager.getApiBaseUrl();
    }

    private RequestSpecification request(Map<String, String> extraHeaders) {
        RequestSpecification requestSpecification = RestAssured.given()
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .log().all();

        if (extraHeaders != null && !extraHeaders.isEmpty()) {
            requestSpecification.headers(extraHeaders);
        }

        addCookies(requestSpecification);
        return requestSpecification;
    }

    private void addCookies(RequestSpecification spec) {
        Cookies cookies = ApiAuthContext.getAuthCookies();
        if (cookies != null && cookies.size() > 0) {
            spec.cookies(cookies);
        }
    }

    private void addQueryParams(RequestSpecification spec, Map<String, ?> queryParams) {
        if (queryParams != null && !queryParams.isEmpty()) {
            spec.queryParams(queryParams);
        }
    }

    private Response executeGet(String url, Map<String, ?> queryParams, Map<String, String> extraHeaders) {
        RequestSpecification spec = request(extraHeaders);
        addQueryParams(spec, queryParams);

        return spec
                .when()
                .get(url)
                .then()
                .log().all()
                .extract()
                .response();
    }

    private String internalUrl(String endpoint) {
        if (endpoint.startsWith("http://") || endpoint.startsWith("https://")) {
            return endpoint;
        }
// Ensure baseUrl does not end with "/" and endpoint starts with "/"
// This prevents double slashes when concatenating and ensures proper URL formatting
// return combined baseUrl + right part of endpoint after ensuring it starts with "/"
        String normalizedBaseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedEndpoint = endpoint.startsWith("/") ? endpoint : "/" + endpoint;
        return normalizedBaseUrl + normalizedEndpoint;
    }

    public Response sendGetRequestWithoutParameters(String endpoint) {
        return executeGet(internalUrl(endpoint), null, null);
    }

    public Response sendGetRequestWithExtraHeaders(String endpoint, Map<String, String> extraHeaders) {
        return executeGet(internalUrl(endpoint), null, extraHeaders);
    }

    // for third party APIs where full URL is provided, we can directly use the full URL without concatenating with base URL
    public Response sendGetRequestWithParameters(String fullUrl, Map<String, ?> queryParams) {
        return executeGet(fullUrl, queryParams, null);
    }

    public Response sendGetRequestWithParametersAndExtraHeaders(String fullUrl, Map<String, ?> queryParams, Map<String, String> extraHeaders) {
        return executeGet(fullUrl, queryParams, extraHeaders);
    }
}
