package com.ioms.steps.api;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.testng.Assert;

import com.ioms.core.ConfigManager;

public class APISteps {
    private Response restAssuredResponse;
    private ClassicHttpResponse apacheResponse;

    @Given("I send a GET request to \"{string}\"")
    public void i_send_a_get_request_to(String path) throws Exception {
        String base = ConfigManager.getBaseUrl();
        // Try with RestAssured for small APIs
        RestAssured.baseURI = base;
        restAssuredResponse = RestAssured.get(path);

        // Also demonstrate Apache HttpClient
        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpGet get = new HttpGet(base + path);
            apacheResponse = client.execute(get, response -> response);
        }
    }

    @Then("the response status should be {int}")
    public void the_response_status_should_be(Integer expectedStatus) {
        if (restAssuredResponse != null) {
            Assert.assertEquals(restAssuredResponse.getStatusCode(), expectedStatus.intValue());
        }
        if (apacheResponse != null) {
            Assert.assertEquals(apacheResponse.getCode(), expectedStatus.intValue());
        }
    }
}
