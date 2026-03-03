package com.ioms.api.pojo;

/**
 * Example POJO for mapping a user API response.
 * Add fields matching the JSON keys in the API response.
 * Use with RestAssured: .as(UserResponse.class)
 */
public class UserResponse {
    private int id;
    private String name;
    private String email;
    private String status;

    // Getters and setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return "UserResponse{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
