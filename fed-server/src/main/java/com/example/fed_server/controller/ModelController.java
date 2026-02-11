package com.example.fed_server.controller;

import com.example.fed_server.entity.Round;
import com.example.fed_server.service.RoundService;
import com.example.fed_server.service.StorageService;
import java.io.IOException;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/models")
public class ModelController {

  private static final Logger logger =
      LoggerFactory.getLogger(ModelController.class);

  private final RoundService roundService;
  private final StorageService storageService;

  public ModelController(RoundService roundService,
                         StorageService storageService) {
    this.roundService = roundService;
    this.storageService = storageService;
  }

  @GetMapping("/global")
  public ResponseEntity<Resource>
  downloadGlobalModel(@RequestParam Integer roundId) {
    try {
      Optional<Round> roundOpt = roundService.getRound(roundId);
      if (roundOpt.isEmpty()) {
        return ResponseEntity.notFound().build();
      }

      Round round = roundOpt.get();
      if (round.getGlobalModelUri() == null) {
        return ResponseEntity.notFound().build();
      }

      byte[] modelBytes =
          storageService.loadArtifact(round.getGlobalModelUri());
      ByteArrayResource resource = new ByteArrayResource(modelBytes);

      logger.info("Serving global model for round {}", roundId);

      return ResponseEntity.ok()
          .contentType(MediaType.APPLICATION_OCTET_STREAM)
          .header(HttpHeaders.CONTENT_DISPOSITION,
                  "attachment; filename=\"model.npz\"")
          .body(resource);

    } catch (IOException e) {
      logger.error("Error loading global model for round {}", roundId, e);
      return ResponseEntity.status(500).build();
    }
  }
}
