package com.example.fed_server.dto;

public class AggregateResponse {

  private boolean aggregated;
  private Integer nextRoundId;
  private String newGlobalModelHash;

  public AggregateResponse() {}

  public AggregateResponse(boolean aggregated, Integer nextRoundId,
                           String newGlobalModelHash) {
    this.aggregated = aggregated;
    this.nextRoundId = nextRoundId;
    this.newGlobalModelHash = newGlobalModelHash;
  }

  public boolean isAggregated() { return aggregated; }

  public void setAggregated(boolean aggregated) {
    this.aggregated = aggregated;
  }

  public Integer getNextRoundId() { return nextRoundId; }

  public void setNextRoundId(Integer nextRoundId) {
    this.nextRoundId = nextRoundId;
  }

  public String getNewGlobalModelHash() { return newGlobalModelHash; }

  public void setNewGlobalModelHash(String newGlobalModelHash) {
    this.newGlobalModelHash = newGlobalModelHash;
  }
}
