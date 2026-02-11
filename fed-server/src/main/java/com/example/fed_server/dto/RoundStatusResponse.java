package com.example.fed_server.dto;

import com.example.fed_server.entity.RoundStatus;
import java.time.LocalDateTime;

public class RoundStatusResponse {

  private Integer roundId;
  private RoundStatus status;
  private Long updatesReceived;
  private Long uniqueClients;
  private Integer minClients;
  private LocalDateTime createdAt;
  private LocalDateTime closedAt;
  private LocalDateTime publishedAt;

  public RoundStatusResponse() {}

  // Getters and Setters

  public Integer getRoundId() { return roundId; }

  public void setRoundId(Integer roundId) { this.roundId = roundId; }

  public RoundStatus getStatus() { return status; }

  public void setStatus(RoundStatus status) { this.status = status; }

  public Long getUpdatesReceived() { return updatesReceived; }

  public void setUpdatesReceived(Long updatesReceived) {
    this.updatesReceived = updatesReceived;
  }

  public Long getUniqueClients() { return uniqueClients; }

  public void setUniqueClients(Long uniqueClients) {
    this.uniqueClients = uniqueClients;
  }

  public Integer getMinClients() { return minClients; }

  public void setMinClients(Integer minClients) {
    this.minClients = minClients;
  }

  public LocalDateTime getCreatedAt() { return createdAt; }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }

  public LocalDateTime getClosedAt() { return closedAt; }

  public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }

  public LocalDateTime getPublishedAt() { return publishedAt; }

  public void setPublishedAt(LocalDateTime publishedAt) {
    this.publishedAt = publishedAt;
  }
}
