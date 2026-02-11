package com.example.fed_server.dto;

public class RegisterClientRequest {

  private String name;

  public RegisterClientRequest() {}

  public RegisterClientRequest(String name) { this.name = name; }

  public String getName() { return name; }

  public void setName(String name) { this.name = name; }
}
