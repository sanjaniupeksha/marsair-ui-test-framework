package com.st.steps.api;

import com.st.api.ApiClient;
import com.st.core.ConfigManager;
import com.st.utils.SoftAssertionUtil;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.apache.velocity.util.introspection.VelPropertySet;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class weatherForecastAPISteps {

    private final ApiClient apiClientRequest;
    private Response internalAPIResponse = null;
    private Response externalAPIResponse = null;

    public weatherForecastAPISteps() {
        this.apiClientRequest = new ApiClient();
    }

    @When("I send a GET request to ioms weather API {string}")
    public void iSendGetRequestToIOMSWeatherApi(String weatherKey) {
        String endpoint = ConfigManager.getExternalApiUrl("internal." + weatherKey);
        internalAPIResponse = apiClientRequest.sendGetRequestWithoutParameters(endpoint);
        SoftAssertionUtil.assertEquals(internalAPIResponse.getStatusCode(), 200,
                "Internal API response status code should be 200");
    }

    @When("I send a GET request to external weather API {string}")
    public void iSendGetRequestToExternalPublicWeatherApi(String configKey) {
        String currentDate = LocalDateTime.now(ZoneId.of("Asia/Singapore"))
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        String url = ConfigManager.getExternalApiUrl(configKey);

        Map<String, Object> requestParams = new LinkedHashMap<>();
        requestParams.put("date", currentDate);

        externalAPIResponse = apiClientRequest.sendGetRequestWithParameters(url, requestParams);
        SoftAssertionUtil.assertEquals(externalAPIResponse.getStatusCode(), 200,
                "External API response status code should be 200");
    }

    @Then("^the weather forecast for area ([^\"]*) should match between internal and external APIs$")
    public void theWeatherForecastForAreaShouldMatchBetweenInternalAndExternalApis(String area) {

        LocalDateTime currentDate = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

        //asserting the weather forecast for the specified area to be not null, not blank and to match each other for both APIs
        String internalForecast = getweatherForecastForArea(internalAPIResponse, area , "internal");
        String externalForecast = getweatherForecastForArea(externalAPIResponse, area , "external");

        SoftAssertionUtil.assertTrue(
                internalForecast != null && !internalForecast.isBlank() && externalForecast != null && !externalForecast.isBlank() && internalForecast.equals(externalForecast),
                "Forecast mismatch for area: " + area + " - Internal: " + internalForecast + ", External: " + externalForecast
        );

        //asserting the timestamp of the weather forecast to be current date and time for both APIs and also to match each other
        String internalTimestamp = getTimeStampForWeatherForecast(internalAPIResponse, "internal");
        internalTimestamp = internalTimestamp.substring(0, internalTimestamp.indexOf(":") - 1);

        String externalTimestamp = getTimeStampForWeatherForecast(externalAPIResponse, "external");
        externalTimestamp = externalTimestamp.substring(0, externalTimestamp.lastIndexOf("T") - 1);

        SoftAssertionUtil.assertEquals(currentDate.format(formatter), internalTimestamp, "Internal API timestamp should be current date and time");
        SoftAssertionUtil.assertEquals( externalTimestamp, internalTimestamp ,"Timestamp mismatch for area: " + area + " - Internal: " + internalTimestamp + ", External: " + externalTimestamp);
    }


    private String getweatherForecastForArea(Response response, String areaName, String type) {
        if (response == null) return null;

        List<Map<String, String>> forecasts;
        if (type.equalsIgnoreCase("internal")) {
            forecasts = response.jsonPath().getList("items[0].forecasts");
        } else {
            forecasts = response.jsonPath().getList("data.items[0].forecasts");
        }

        if (forecasts == null || forecasts.isEmpty()) return null;

        for (Map<String, String> forecast : forecasts) {
            if (areaName.equalsIgnoreCase(forecast.get("area"))) {
                return forecast.get("forecast");
            }
        }
        return null;
    }

    private String getTimeStampForWeatherForecast(Response response, String type) {
        if (response == null) return null;

        String timestamp;
        if (type.equalsIgnoreCase("internal")) {
            timestamp = response.jsonPath().getString("items[0].timestamp");
        } else {
            return response.jsonPath().getString("data.items[0].timestamp");
        }

        return (timestamp == null || timestamp.isBlank()) ? null : timestamp;
    }
}
