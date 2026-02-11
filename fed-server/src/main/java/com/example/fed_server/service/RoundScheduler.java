package com.example.fed_server.service;

import com.example.fed_server.entity.Round;
import com.example.fed_server.entity.RoundStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RoundScheduler {

  private static final Logger logger =
      LoggerFactory.getLogger(RoundScheduler.class);

  private final RoundService roundService;
  private final RoundAggregationService roundAggregationService;

  @Value("${fedml.round.min-clients:3}") private Integer defaultMinClients;

  @Value("${fedml.round.timeout-seconds:120}")
  private Integer defaultTimeoutSeconds;

  public RoundScheduler(RoundService roundService,
                        RoundAggregationService roundAggregationService) {
    this.roundService = roundService;
    this.roundAggregationService = roundAggregationService;
  }

  @Scheduled(fixedDelayString = "${fedml.round.scheduler-interval-ms:10000}")
  public void checkRounds() {
    Round currentRound = roundService.getCurrentOrCreateRound(
        defaultMinClients, defaultTimeoutSeconds);

    if (currentRound.getStatus() != RoundStatus.OPEN) {
      return;
    }

    if (!roundService.shouldCloseRound(currentRound)) {
      return;
    }

    AggregationResult result = roundAggregationService.aggregateRound(
        currentRound.getRoundId(), defaultMinClients, defaultTimeoutSeconds);

    if (result.getStatus() == AggregationStatus.AGGREGATED) {
      logger.info("Scheduled aggregation complete for round {}",
                  currentRound.getRoundId());
    } else if (result.getStatus() != AggregationStatus.INSUFFICIENT_UPDATES) {
      logger.warn("Scheduled aggregation skipped for round {}: {}",
                  currentRound.getRoundId(), result.getMessage());
    }
  }
}
