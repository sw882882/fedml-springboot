package com.example.fed_server.controller;

import com.example.fed_server.dto.*;
import com.example.fed_server.entity.Round;
import com.example.fed_server.entity.RoundStatus;
import com.example.fed_server.entity.Update;
import com.example.fed_server.repository.UpdateRepository;
import com.example.fed_server.service.AggregationResult;
import com.example.fed_server.service.AggregationService;
import com.example.fed_server.service.AggregationStatus;
import com.example.fed_server.service.ClientService;
import com.example.fed_server.service.RoundAggregationService;
import com.example.fed_server.service.RoundService;
import com.example.fed_server.service.StorageService;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/rounds")
public class RoundController {

  private static final Logger logger =
      LoggerFactory.getLogger(RoundController.class);

  private final RoundService roundService;
  private final ClientService clientService;
  private final StorageService storageService;
  private final UpdateRepository updateRepository;
  private final AggregationService aggregationService;
  private final RoundAggregationService roundAggregationService;

  @Value("${fedml.round.min-clients:3}") private Integer defaultMinClients;

  @Value("${fedml.round.timeout-seconds:120}")
  private Integer defaultTimeoutSeconds;

  public RoundController(RoundService roundService, ClientService clientService,
                         StorageService storageService,
                         UpdateRepository updateRepository,
                         AggregationService aggregationService,
                         RoundAggregationService roundAggregationService) {
    this.roundService = roundService;
    this.clientService = clientService;
    this.storageService = storageService;
    this.updateRepository = updateRepository;
    this.aggregationService = aggregationService;
    this.roundAggregationService = roundAggregationService;
  }

  @GetMapping("/current")
  public ResponseEntity<CurrentRoundResponse> getCurrentRound() {
    Round round = roundService.getCurrentOrCreateRound(defaultMinClients,
                                                       defaultTimeoutSeconds);

    CurrentRoundResponse response = new CurrentRoundResponse();
    response.setRoundId(round.getRoundId());
    response.setStatus(round.getStatus());
    response.setMinClients(round.getMinClients());
    response.setTimeoutSeconds(round.getTimeoutSeconds());
    response.setCreatedAt(round.getCreatedAt());
    response.setDeadlineAt(
        round.getCreatedAt().plusSeconds(round.getTimeoutSeconds()));
    response.setUpdatesReceived(
        roundService.getUpdateCount(round.getRoundId()));

    if (round.getGlobalModelUri() != null) {
      GlobalModelInfo modelInfo = new GlobalModelInfo(
          round.getGlobalModelFormat(), round.getGlobalModelHash(),
          "/api/v1/models/global?roundId=" + round.getRoundId());
      response.setGlobalModel(modelInfo);
    }

    return ResponseEntity.ok(response);
  }

  @GetMapping("/{roundId}")
  public ResponseEntity<RoundStatusResponse>
  getRoundStatus(@PathVariable Integer roundId) {
    Optional<Round> roundOpt = roundService.getRound(roundId);
    if (roundOpt.isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    Round round = roundOpt.get();
    RoundStatusResponse response = new RoundStatusResponse();
    response.setRoundId(round.getRoundId());
    response.setStatus(round.getStatus());
    response.setUpdatesReceived(roundService.getUpdateCount(roundId));
    response.setUniqueClients(roundService.getUniqueClientCount(roundId));
    response.setMinClients(round.getMinClients());
    response.setCreatedAt(round.getCreatedAt());
    response.setClosedAt(round.getClosedAt());
    response.setPublishedAt(round.getPublishedAt());

    return ResponseEntity.ok(response);
  }

  @PostMapping("/{roundId}/updates")
  public ResponseEntity<?>
  submitUpdate(@PathVariable Integer roundId,
               @RequestParam("clientId") UUID clientId,
               @RequestParam("numSamples") Integer numSamples,
               @RequestParam("baseModelHash") String baseModelHash,
               @RequestParam("delta") MultipartFile deltaFile) {

    try {
      if (numSamples == null || numSamples <= 0) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body("numSamples must be greater than 0");
      }

      if (deltaFile == null || deltaFile.isEmpty()) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body("Delta file is required");
      }

      // Validate client
      if (!clientService.isClientActive(clientId)) {
        logger.warn("Rejected update from unknown or inactive client: {}",
                    clientId);
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("Client not active");
      }

      // Validate round exists and is open
      Optional<Round> roundOpt = roundService.getRound(roundId);
      if (roundOpt.isEmpty()) {
        return ResponseEntity.notFound().build();
      }

      Round round = roundOpt.get();
      if (round.getStatus() != RoundStatus.OPEN) {
        logger.warn("Rejected update for closed round: {}", roundId);
        return ResponseEntity.status(HttpStatus.GONE).body("Round is closed");
      }

      if (round.getGlobalModelUri() == null) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body("Global model not available for this round");
      }

      // Check for duplicate update
      if (roundService.hasClientSubmittedUpdate(roundId, clientId)) {
        logger.warn("Duplicate update from client {} for round {}", clientId,
                    roundId);
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body("Update already submitted for this round");
      }

      // Validate base model hash
      if (round.getGlobalModelHash() != null &&
          !round.getGlobalModelHash().equals(baseModelHash)) {
        logger.warn("Base model hash mismatch. Expected: {}, Got: {}",
                    round.getGlobalModelHash(), baseModelHash);
        return ResponseEntity.status(HttpStatus.PRECONDITION_FAILED)
            .body("Base model hash mismatch");
      }

      // Store delta
      byte[] deltaBytes = deltaFile.getBytes();
      try {
        aggregationService.validateDelta(round.getGlobalModelUri(), deltaBytes,
                                         clientId.toString());
      } catch (IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body(e.getMessage());
      }
      String deltaUri =
          storageService.storeDelta(roundId, clientId, deltaBytes);
      String deltaHash = storageService.computeHash(deltaBytes);

      // Create update record
      Update update = new Update(roundId, clientId, numSamples);
      update.setDeltaUri(deltaUri);
      update.setDeltaHash(deltaHash);
      update = updateRepository.save(update);

      // Update client last seen
      clientService.updateLastSeen(clientId);

      logger.info("Accepted update {} from client {} for round {}",
                  update.getUpdateId(), clientId, roundId);

      SubmitUpdateResponse response =
          new SubmitUpdateResponse(true, update.getUpdateId());
      return ResponseEntity.ok(response);

    } catch (IOException e) {
      logger.error("Error storing delta", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Error storing delta");
    }
  }

  @PostMapping("/{roundId}/aggregate")
  public ResponseEntity<?> triggerAggregation(@PathVariable Integer roundId) {
    AggregationResult result = roundAggregationService.aggregateRound(
        roundId, defaultMinClients, defaultTimeoutSeconds);

    if (result.getStatus() == AggregationStatus.NOT_FOUND) {
      return ResponseEntity.notFound().build();
    }

    if (result.getStatus() == AggregationStatus.NOT_OPEN) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(result.getMessage());
    }

    if (result.getStatus() == AggregationStatus.INSUFFICIENT_UPDATES) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(result.getMessage());
    }

    if (result.getStatus() == AggregationStatus.ERROR) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(result.getMessage());
    }

    AggregateResponse response = new AggregateResponse(
        true, result.getNextRoundId(), result.getNewGlobalModelHash());
    return ResponseEntity.ok(response);
  }
}
