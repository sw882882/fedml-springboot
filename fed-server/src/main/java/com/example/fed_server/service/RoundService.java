package com.example.fed_server.service;

import com.example.fed_server.entity.Round;
import com.example.fed_server.entity.RoundStatus;
import com.example.fed_server.entity.Update;
import com.example.fed_server.entity.UpdateStatus;
import com.example.fed_server.repository.RoundRepository;
import com.example.fed_server.repository.UpdateRepository;
import java.time.LocalDateTime;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoundService {

  private static final Logger logger =
      LoggerFactory.getLogger(RoundService.class);

  private final RoundRepository roundRepository;
  private final UpdateRepository updateRepository;

  public RoundService(RoundRepository roundRepository,
                      UpdateRepository updateRepository) {
    this.roundRepository = roundRepository;
    this.updateRepository = updateRepository;
  }

  /**
   * Get the current open round, or create a new one if none exists.
   */
  @Transactional
  public Round getCurrentOrCreateRound(Integer minClients,
                                       Integer timeoutSeconds) {
    Optional<Round> currentRound =
        roundRepository.findFirstByStatusOrderByRoundIdDesc(RoundStatus.OPEN);

    if (currentRound.isPresent()) {
      return currentRound.get();
    }

    Optional<Round> latestRound = roundRepository.findTopByOrderByRoundIdDesc();

    // Create new round using the latest published global model if available
    Round newRound = new Round(minClients, timeoutSeconds);
    if (latestRound.isPresent()) {
      Round last = latestRound.get();
      newRound.setGlobalModelUri(last.getGlobalModelUri());
      newRound.setGlobalModelHash(last.getGlobalModelHash());
      newRound.setGlobalModelFormat(last.getGlobalModelFormat());
    }
    newRound = roundRepository.save(newRound);
    logger.info("Created new round with ID: {}", newRound.getRoundId());
    return newRound;
  }

  /**
   * Get a round by ID.
   */
  public Optional<Round> getRound(Integer roundId) {
    return roundRepository.findById(roundId);
  }

  /**
   * Get count of updates for a round.
   */
  public Long getUpdateCount(Integer roundId) {
    return updateRepository.countByRoundId(roundId);
  }

  /**
   * Get count of unique clients for a round.
   */
  public Long getUniqueClientCount(Integer roundId) {
    return updateRepository.countDistinctClientIdByRoundId(roundId);
  }

  /**
   * Check if a round should be closed based on min clients or timeout.
   */
  public boolean shouldCloseRound(Round round) {
    Long updateCount = getUpdateCount(round.getRoundId());

    // Close if we have enough updates
    if (updateCount >= round.getMinClients()) {
      return true;
    }

    // Close if timeout reached and we have at least 1 update
    LocalDateTime deadline =
        round.getCreatedAt().plusSeconds(round.getTimeoutSeconds());
    if (LocalDateTime.now().isAfter(deadline) && updateCount >= 1) {
      return true;
    }

    return false;
  }

  /**
   * Transition a round to AGGREGATING status.
   */
  @Transactional
  public void closeRound(Integer roundId) {
    Optional<Round> roundOpt = roundRepository.findById(roundId);
    if (roundOpt.isPresent()) {
      Round round = roundOpt.get();
      round.setStatus(RoundStatus.AGGREGATING);
      round.setClosedAt(LocalDateTime.now());
      roundRepository.save(round);
      logger.info("Round {} closed for aggregation", roundId);
    }
  }

  /**
   * Transition a round to PUBLISHED status and create next round.
   */
  @Transactional
  public Round publishRoundAndCreateNext(Integer roundId, String globalModelUri,
                                         String globalModelHash,
                                         Integer minClients,
                                         Integer timeoutSeconds) {
    Optional<Round> roundOpt = roundRepository.findById(roundId);
    if (roundOpt.isEmpty()) {
      throw new IllegalArgumentException("Round not found: " + roundId);
    }

    Round round = roundOpt.get();
    round.setStatus(RoundStatus.PUBLISHED);
    round.setPublishedAt(LocalDateTime.now());
    round.setGlobalModelUri(globalModelUri);
    round.setGlobalModelHash(globalModelHash);
    roundRepository.save(round);
    logger.info("Round {} published with new global model", roundId);

    // Create next round with the new global model
    Round nextRound = new Round(minClients, timeoutSeconds);
    nextRound.setGlobalModelUri(globalModelUri);
    nextRound.setGlobalModelHash(globalModelHash);
    nextRound = roundRepository.save(nextRound);
    logger.info("Created next round with ID: {}", nextRound.getRoundId());

    return nextRound;
  }

  /**
   * Check if an update already exists for a client in a round.
   */
  public boolean hasClientSubmittedUpdate(Integer roundId, UUID clientId) {
    return updateRepository.findByRoundIdAndClientId(roundId, clientId)
        .isPresent();
  }

  /**
   * Get all accepted updates for a round.
   */
  public List<Update> getAcceptedUpdates(Integer roundId) {
    return updateRepository.findByRoundIdAndStatus(roundId,
                                                   UpdateStatus.ACCEPTED);
  }
}
