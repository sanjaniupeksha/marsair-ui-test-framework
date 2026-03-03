package com.ioms.api;

import com.ioms.api.pojo.UserResponse;
import io.restassured.RestAssured;
import io.restassured.response.Response;

/**
 * Example usage of a POJO for API response mapping with RestAssured.
 */
public class ApiExample {
    public static void main(String[] args) {
        // Example GET request to fetch a user (replace with your actual endpoint)
        Response response = RestAssured.get("https://jsonplaceholder.typicode.com/users/1");

        // Map JSON response to POJO
        UserResponse user = response.as(UserResponse.class);

        // Use POJO fields in your test/assertions
        System.out.println("User ID: " + user.getId());
        System.out.println("Name: " + user.getName());
        System.out.println("Email: " + user.getEmail());
        System.out.println("Status: " + user.getStatus()); // May be null if not present in response
    }
}
