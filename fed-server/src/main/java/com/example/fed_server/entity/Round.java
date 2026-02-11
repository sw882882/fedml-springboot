package com.example.fed_server.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "rounds")
public class Round {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "round_id")
  private Integer roundId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private RoundStatus status;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "closed_at") private LocalDateTime closedAt;

  @Column(name = "published_at") private LocalDateTime publishedAt;

  @Column(name = "min_clients", nullable = false) private Integer minClients;

  @Column(name = "timeout_seconds", nullable = false)
  private Integer timeoutSeconds;

  @Column(name = "global_model_uri") private String globalModelUri;

  @Column(name = "global_model_hash") private String globalModelHash;

  @Column(name = "global_model_format") private String globalModelFormat;

  public Round() {}

  public Round(Integer minClients, Integer timeoutSeconds) {
    this.status = RoundStatus.OPEN;
    this.createdAt = LocalDateTime.now();
    this.minClients = minClients;
    this.timeoutSeconds = timeoutSeconds;
    this.globalModelFormat = "NPZ_FLOAT32";
  }

  // Getters and Setters

  public Integer getRoundId() { return roundId; }

  public void setRoundId(Integer roundId) { this.roundId = roundId; }

  public RoundStatus getStatus() { return status; }

  public void setStatus(RoundStatus status) { this.status = status; }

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

  public Integer getMinClients() { return minClients; }

  public void setMinClients(Integer minClients) {
    this.minClients = minClients;
  }

  public Integer getTimeoutSeconds() { return timeoutSeconds; }

  public void setTimeoutSeconds(Integer timeoutSeconds) {
    this.timeoutSeconds = timeoutSeconds;
  }

  public String getGlobalModelUri() { return globalModelUri; }

  public void setGlobalModelUri(String globalModelUri) {
    this.globalModelUri = globalModelUri;
  }

  public String getGlobalModelHash() { return globalModelHash; }

  public void setGlobalModelHash(String globalModelHash) {
    this.globalModelHash = globalModelHash;
  }

  public String getGlobalModelFormat() { return globalModelFormat; }

  public void setGlobalModelFormat(String globalModelFormat) {
    this.globalModelFormat = globalModelFormat;
  }
}
