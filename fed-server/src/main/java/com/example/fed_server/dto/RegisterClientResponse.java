package com.example.fed_server.dto;

import java.util.UUID;

public class RegisterClientResponse {

  private UUID clientId;

  public RegisterClientResponse() {}

  public RegisterClientResponse(UUID clientId) { this.clientId = clientId; }

  public UUID getClientId() { return clientId; }

  public void setClientId(UUID clientId) { this.clientId = clientId; }
}
