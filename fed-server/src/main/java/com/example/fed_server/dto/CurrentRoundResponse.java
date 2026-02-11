package com.example.fed_server.dto;

import com.example.fed_server.entity.RoundStatus;
import java.time.LocalDateTime;

public class CurrentRoundResponse {

  private Integer roundId;
  private RoundStatus status;
  private Integer minClients;
  private Integer timeoutSeconds;
  private LocalDateTime createdAt;
  private LocalDateTime deadlineAt;
  private GlobalModelInfo globalModel;
  private Long updatesReceived;

  public CurrentRoundResponse() {}

  // Getters and Setters

  public Integer getRoundId() { return roundId; }

  public void setRoundId(Integer roundId) { this.roundId = roundId; }

  public RoundStatus getStatus() { return status; }

  public void setStatus(RoundStatus status) { this.status = status; }

  public Integer getMinClients() { return minClients; }

  public void setMinClients(Integer minClients) {
    this.minClients = minClients;
  }

  public Integer getTimeoutSeconds() { return timeoutSeconds; }

  public void setTimeoutSeconds(Integer timeoutSeconds) {
    this.timeoutSeconds = timeoutSeconds;
  }

  public LocalDateTime getCreatedAt() { return createdAt; }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }

  public LocalDateTime getDeadlineAt() { return deadlineAt; }

  public void setDeadlineAt(LocalDateTime deadlineAt) {
    this.deadlineAt = deadlineAt;
  }

  public GlobalModelInfo getGlobalModel() { return globalModel; }

  public void setGlobalModel(GlobalModelInfo globalModel) {
    this.globalModel = globalModel;
  }

  public Long getUpdatesReceived() { return updatesReceived; }

  public void setUpdatesReceived(Long updatesReceived) {
    this.updatesReceived = updatesReceived;
  }
}
