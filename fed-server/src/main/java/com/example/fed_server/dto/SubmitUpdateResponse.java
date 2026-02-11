package com.example.fed_server.dto;

import java.util.UUID;

public class SubmitUpdateResponse {

  private boolean accepted;
  private UUID updateId;

  public SubmitUpdateResponse() {}

  public SubmitUpdateResponse(boolean accepted, UUID updateId) {
    this.accepted = accepted;
    this.updateId = updateId;
  }

  public boolean isAccepted() { return accepted; }

  public void setAccepted(boolean accepted) { this.accepted = accepted; }

  public UUID getUpdateId() { return updateId; }

  public void setUpdateId(UUID updateId) { this.updateId = updateId; }
}
