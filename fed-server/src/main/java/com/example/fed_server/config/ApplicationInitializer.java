package com.example.fed_server.config;

import com.example.fed_server.entity.Round;
import com.example.fed_server.entity.RoundStatus;
import com.example.fed_server.repository.RoundRepository;
import com.example.fed_server.service.StorageService;
import com.example.fed_server.util.NpyUtils;
import jakarta.annotation.PostConstruct;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Application initialization component.
 * Sets up storage directories and creates initial seed model if needed.
 */
@Component
public class ApplicationInitializer {

  private static final Logger logger =
      LoggerFactory.getLogger(ApplicationInitializer.class);

  private final StorageService storageService;
  private final RoundRepository roundRepository;

  @Value("${fedml.round.min-clients:3}") private Integer defaultMinClients;

  @Value("${fedml.round.timeout-seconds:120}")
  private Integer defaultTimeoutSeconds;

  @Value("${fedml.model.type:linear}") private String modelType;

  public ApplicationInitializer(StorageService storageService,
                                RoundRepository roundRepository) {
    this.storageService = storageService;
    this.roundRepository = roundRepository;
  }

  @PostConstruct
  public void initialize() {
    try {
      logger.info("Initializing FedML Server...");
      logger.info("Model type: {}", modelType);

      // Initialize storage directories
      storageService.initializeStorage();

      // Create initial round with seed model if no rounds exist
      Optional<Round> existingRound =
          roundRepository.findTopByOrderByRoundIdDesc();
      if (existingRound.isEmpty()) {
        logger.info("No existing rounds found. Creating initial round with "
                    + "seed model...");
        createInitialRoundWithSeedModel();
      } else {
        logger.info("Found existing rounds. Skipping seed model creation.");
      }

      logger.info("FedML Server initialization complete.");

    } catch (Exception e) {
      logger.error("Error during application initialization", e);
      throw new RuntimeException("Failed to initialize application", e);
    }
  }

  /**
   * Create a seed model based on configured model type.
   * Supports "linear" (default) and "cnn" (for FEMNIST).
   */
  private void createInitialRoundWithSeedModel() throws IOException {
    byte[] seedModelBytes;

    if ("cnn".equalsIgnoreCase(modelType)) {
      logger.info("Creating CNN seed model for FEMNIST...");
      seedModelBytes = createCNNSeedModel();
    } else {
      logger.info("Creating linear seed model...");
      seedModelBytes = createLinearSeedModel();
    }

    // Store seed model
    String modelUri = storageService.storeGlobalModel(1, seedModelBytes);
    String modelHash = storageService.computeHash(seedModelBytes);

    // Create initial round
    Round initialRound = new Round(defaultMinClients, defaultTimeoutSeconds);
    initialRound.setGlobalModelUri(modelUri);
    initialRound.setGlobalModelHash(modelHash);
    initialRound.setGlobalModelFormat("NPZ_FLOAT32");
    initialRound.setStatus(RoundStatus.OPEN);

    roundRepository.save(initialRound);

    logger.info("Created initial round 1 with seed model. Hash: {}", modelHash);
  }

  /**
   * Create a dummy NPZ file with CNN seed model weights for FEMNIST.
   *
   * CNN architecture:
   * - conv1: Conv2d(1, 32, kernel=3, padding=1) -> 32 * 1 * 3 * 3 + 32 = 320
   * params
   * - conv2: Conv2d(32, 64, kernel=3, padding=1) -> 64 * 32 * 3 * 3 + 64 =
   * 18496 params
   * - fc1: Linear(64*7*7, 128) -> 64*7*7 * 128 + 128 = 409728 params
   * - fc2: Linear(128, 10) -> 128 * 10 + 10 = 1290 params
   */
  private byte[] createCNNSeedModel() throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();

    try (ZipOutputStream zos = new ZipOutputStream(baos)) {
      // CNN model parameters
      // conv1.weight: 32 * 1 * 3 * 3 = 288
      zos.putNextEntry(new ZipEntry("conv1.weight.npy"));
      zos.write(createNpyArray(288, 0.01f));
      zos.closeEntry();

      // conv1.bias: 32
      zos.putNextEntry(new ZipEntry("conv1.bias.npy"));
      zos.write(createNpyArray(32, 0.0f));
      zos.closeEntry();

      // conv2.weight: 64 * 32 * 3 * 3 = 18432
      zos.putNextEntry(new ZipEntry("conv2.weight.npy"));
      zos.write(createNpyArray(18432, 0.01f));
      zos.closeEntry();

      // conv2.bias: 64
      zos.putNextEntry(new ZipEntry("conv2.bias.npy"));
      zos.write(createNpyArray(64, 0.0f));
      zos.closeEntry();

      // fc1.weight: 64*7*7 * 128 = 401408
      zos.putNextEntry(new ZipEntry("fc1.weight.npy"));
      zos.write(createNpyArray(401408, 0.001f));
      zos.closeEntry();

      // fc1.bias: 128
      zos.putNextEntry(new ZipEntry("fc1.bias.npy"));
      zos.write(createNpyArray(128, 0.0f));
      zos.closeEntry();

      // fc2.weight: 128 * 10 = 1280
      zos.putNextEntry(new ZipEntry("fc2.weight.npy"));
      zos.write(createNpyArray(1280, 0.001f));
      zos.closeEntry();

      // fc2.bias: 10
      zos.putNextEntry(new ZipEntry("fc2.bias.npy"));
      zos.write(createNpyArray(10, 0.0f));
      zos.closeEntry();
    }

    return baos.toByteArray();
  }

  /**
   * Create a dummy NPZ file with linear model seed weights.
   * This is a placeholder - replace with actual model initialization logic.
   */
  private byte[] createLinearSeedModel() throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();

    try (ZipOutputStream zos = new ZipOutputStream(baos)) {
      // Create layer1.weight (10x5 = 50 floats)
      zos.putNextEntry(new ZipEntry("layer1.weight.npy"));
      zos.write(createNpyArray(50, 0.1f));
      zos.closeEntry();

      // Create layer1.bias (10 floats)
      zos.putNextEntry(new ZipEntry("layer1.bias.npy"));
      zos.write(createNpyArray(10, 0.0f));
      zos.closeEntry();

      // Create layer2.weight (5x10 = 50 floats)
      zos.putNextEntry(new ZipEntry("layer2.weight.npy"));
      zos.write(createNpyArray(50, 0.1f));
      zos.closeEntry();

      // Create layer2.bias (5 floats)
      zos.putNextEntry(new ZipEntry("layer2.bias.npy"));
      zos.write(createNpyArray(5, 0.0f));
      zos.closeEntry();
    }

    return baos.toByteArray();
  }

  /**
   * Create a simple NPY array filled with a constant value.
   */
  private byte[] createNpyArray(int size, float fillValue) {
    float[] values = new float[size];
    for (int i = 0; i < size; i++) {
      values[i] = fillValue;
    }
    return NpyUtils.writeFloat32Npy(values);
  }
}
