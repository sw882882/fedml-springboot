package com.example.fed_server.service;

import com.example.fed_server.entity.Round;
import com.example.fed_server.entity.RoundStatus;
import com.example.fed_server.entity.Update;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RoundAggregationService {

  private static final Logger logger =
      LoggerFactory.getLogger(RoundAggregationService.class);

  private final RoundService roundService;
  private final AggregationService aggregationService;
  private final StorageService storageService;

  public RoundAggregationService(RoundService roundService,
                                 AggregationService aggregationService,
                                 StorageService storageService) {
    this.roundService = roundService;
    this.aggregationService = aggregationService;
    this.storageService = storageService;
  }

  public AggregationResult aggregateRound(Integer roundId, Integer minClients,
                                          Integer timeoutSeconds) {
    Optional<Round> roundOpt = roundService.getRound(roundId);
    if (roundOpt.isEmpty()) {
      return AggregationResult.notFound("Round not found: " + roundId);
    }

    Round round = roundOpt.get();
    if (round.getStatus() != RoundStatus.OPEN) {
      return AggregationResult.notOpen("Round is not open");
    }

    Long updateCount = roundService.getUpdateCount(roundId);
    if (updateCount < round.getMinClients()) {
      return AggregationResult.insufficientUpdates(
          "Insufficient updates: " + updateCount + " < " +
          round.getMinClients());
    }

    if (round.getGlobalModelUri() == null) {
      return AggregationResult.error("Global model missing for round: " +
                                     roundId);
    }

    try {
      roundService.closeRound(roundId);

      List<Update> updates = roundService.getAcceptedUpdates(roundId);
      byte[] newGlobalModelBytes = aggregationService.aggregateDeltas(
          round.getGlobalModelUri(), updates);

      String newModelUri =
          storageService.storeGlobalModel(roundId + 1, newGlobalModelBytes);
      String newModelHash = storageService.computeHash(newGlobalModelBytes);

      Round nextRound = roundService.publishRoundAndCreateNext(
          roundId, newModelUri, newModelHash, minClients, timeoutSeconds);

      logger.info("Aggregation completed for round {}. Next round: {}", roundId,
                  nextRound.getRoundId());

      return AggregationResult.aggregated(nextRound.getRoundId(), newModelHash);
    } catch (Exception e) {
      logger.error("Aggregation failed for round {}", roundId, e);
      return AggregationResult.error("Aggregation failed: " + e.getMessage());
    }
  }
}
