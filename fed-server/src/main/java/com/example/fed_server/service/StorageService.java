package com.example.fed_server.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class StorageService {

  private static final Logger logger =
      LoggerFactory.getLogger(StorageService.class);

  @Value("${fedml.storage.root:./data/artifacts}") private String storageRoot;

  /**
   * Store a global model for a given round.
   * Returns the relative URI path.
   */
  public String storeGlobalModel(Integer roundId, byte[] modelData)
      throws IOException {
    Path dirPath = Paths.get(storageRoot, "global", "round_" + roundId);
    Files.createDirectories(dirPath);

    Path filePath = dirPath.resolve("model.npz");
    Files.write(filePath, modelData);

    String relativeUri = "global/round_" + roundId + "/model.npz";
    logger.info("Stored global model for round {} at {}", roundId, relativeUri);
    return relativeUri;
  }

  /**
   * Store a delta update for a given round and client.
   * Returns the relative URI path.
   */
  public String storeDelta(Integer roundId, UUID clientId, byte[] deltaData)
      throws IOException {
    Path dirPath = Paths.get(storageRoot, "deltas", "round_" + roundId);
    Files.createDirectories(dirPath);

    Path filePath = dirPath.resolve("client_" + clientId.toString() + ".npz");
    Files.write(filePath, deltaData);

    String relativeUri =
        "deltas/round_" + roundId + "/client_" + clientId.toString() + ".npz";
    logger.info("Stored delta for round {} client {} at {}", roundId, clientId,
                relativeUri);
    return relativeUri;
  }

  /**
   * Retrieve artifact bytes by relative URI.
   */
  public byte[] loadArtifact(String relativeUri) throws IOException {
    Path filePath = Paths.get(storageRoot, relativeUri);
    if (!Files.exists(filePath)) {
      throw new IOException("Artifact not found: " + relativeUri);
    }
    return Files.readAllBytes(filePath);
  }

  /**
   * Compute SHA-256 hash of byte array.
   */
  public String computeHash(byte[] data) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hashBytes = digest.digest(data);
      return "sha256:" + HexFormat.of().formatHex(hashBytes);
    } catch (NoSuchAlgorithmException e) {
      throw new RuntimeException("SHA-256 algorithm not available", e);
    }
  }

  /**
   * Initialize storage directories if they don't exist.
   */
  public void initializeStorage() throws IOException {
    Path root = Paths.get(storageRoot);
    Files.createDirectories(root);
    Files.createDirectories(root.resolve("global"));
    Files.createDirectories(root.resolve("deltas"));
    logger.info("Storage initialized at: {}", root.toAbsolutePath());
  }
}
