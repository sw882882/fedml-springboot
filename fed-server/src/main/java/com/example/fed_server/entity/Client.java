package com.example.fed_server.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "clients")
public class Client {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(name = "client_id")
  private UUID clientId;

  @Column(nullable = false) private String name;

  @Column(name = "registered_at", nullable = false)
  private LocalDateTime registeredAt;

  @Column(name = "last_seen_at") private LocalDateTime lastSeenAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ClientStatus status;

  public Client() {}

  public Client(String name) {
    this.name = name;
    this.registeredAt = LocalDateTime.now();
    this.lastSeenAt = LocalDateTime.now();
    this.status = ClientStatus.ACTIVE;
  }

  // Getters and Setters

  public UUID getClientId() { return clientId; }

  public void setClientId(UUID clientId) { this.clientId = clientId; }

  public String getName() { return name; }

  public void setName(String name) { this.name = name; }

  public LocalDateTime getRegisteredAt() { return registeredAt; }

  public void setRegisteredAt(LocalDateTime registeredAt) {
    this.registeredAt = registeredAt;
  }

  public LocalDateTime getLastSeenAt() { return lastSeenAt; }

  public void setLastSeenAt(LocalDateTime lastSeenAt) {
    this.lastSeenAt = lastSeenAt;
  }

  public ClientStatus getStatus() { return status; }

  public void setStatus(ClientStatus status) { this.status = status; }
}
