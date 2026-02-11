package com.example.fed_server.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "updates",
       uniqueConstraints =
       { @UniqueConstraint(columnNames = {"round_id", "client_id"}) })
public class Update {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(name = "update_id")
  private UUID updateId;

  @Column(name = "round_id", nullable = false) private Integer roundId;

  @Column(name = "client_id", nullable = false) private UUID clientId;

  @Column(name = "num_samples", nullable = false) private Integer numSamples;

  @Column(name = "delta_uri") private String deltaUri;

  @Column(name = "delta_hash") private String deltaHash;

  @Column(name = "received_at", nullable = false)
  private LocalDateTime receivedAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private UpdateStatus status;

  public Update() {}

  public Update(Integer roundId, UUID clientId, Integer numSamples) {
    this.roundId = roundId;
    this.clientId = clientId;
    this.numSamples = numSamples;
    this.receivedAt = LocalDateTime.now();
    this.status = UpdateStatus.ACCEPTED;
  }

  // Getters and Setters

  public UUID getUpdateId() { return updateId; }

  public void setUpdateId(UUID updateId) { this.updateId = updateId; }

  public Integer getRoundId() { return roundId; }

  public void setRoundId(Integer roundId) { this.roundId = roundId; }

  public UUID getClientId() { return clientId; }

  public void setClientId(UUID clientId) { this.clientId = clientId; }

  public Integer getNumSamples() { return numSamples; }

  public void setNumSamples(Integer numSamples) {
    this.numSamples = numSamples;
  }

  public String getDeltaUri() { return deltaUri; }

  public void setDeltaUri(String deltaUri) { this.deltaUri = deltaUri; }

  public String getDeltaHash() { return deltaHash; }

  public void setDeltaHash(String deltaHash) { this.deltaHash = deltaHash; }

  public LocalDateTime getReceivedAt() { return receivedAt; }

  public void setReceivedAt(LocalDateTime receivedAt) {
    this.receivedAt = receivedAt;
  }

  public UpdateStatus getStatus() { return status; }

  public void setStatus(UpdateStatus status) { this.status = status; }
}
