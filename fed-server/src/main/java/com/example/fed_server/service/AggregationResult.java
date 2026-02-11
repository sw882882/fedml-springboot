package com.example.fed_server.service;

public class AggregationResult {

  private final AggregationStatus status;
  private final String message;
  private final Integer nextRoundId;
  private final String newGlobalModelHash;

  private AggregationResult(AggregationStatus status, String message,
                            Integer nextRoundId, String newGlobalModelHash) {
    this.status = status;
    this.message = message;
    this.nextRoundId = nextRoundId;
    this.newGlobalModelHash = newGlobalModelHash;
  }

  public static AggregationResult aggregated(Integer nextRoundId,
                                             String newGlobalModelHash) {
    return new AggregationResult(AggregationStatus.AGGREGATED, "Aggregated",
                                 nextRoundId, newGlobalModelHash);
  }

  public static AggregationResult notFound(String message) {
    return new AggregationResult(AggregationStatus.NOT_FOUND, message, null,
                                 null);
  }

  public static AggregationResult notOpen(String message) {
    return new AggregationResult(AggregationStatus.NOT_OPEN, message, null,
                                 null);
  }

  public static AggregationResult insufficientUpdates(String message) {
    return new AggregationResult(AggregationStatus.INSUFFICIENT_UPDATES,
                                 message, null, null);
  }

  public static AggregationResult error(String message) {
    return new AggregationResult(AggregationStatus.ERROR, message, null, null);
  }

  public AggregationStatus getStatus() { return status; }

  public String getMessage() { return message; }

  public Integer getNextRoundId() { return nextRoundId; }

  public String getNewGlobalModelHash() { return newGlobalModelHash; }
}
