package com.example.fed_server.service;

import com.example.fed_server.entity.Update;
import com.example.fed_server.util.NpyUtils;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Service for aggregating delta updates using FedAvg algorithm.
 *
 * Implements the delta-based FedAvg formula:
 * w_{t+1} = w_t + (Σ n_k * Δ_k) / Σ n_k
 *
 * Where:
 * - w_t is the current global model
 * - Δ_k is the delta from client k
 * - n_k is the number of samples from client k
 */
@Service
public class AggregationService {

  private static final Logger logger =
      LoggerFactory.getLogger(AggregationService.class);

  private final StorageService storageService;

  public AggregationService(StorageService storageService) {
    this.storageService = storageService;
  }

  /**
   * Aggregate deltas and produce a new global model.
   *
   * @param currentGlobalModelUri URI of the current global model
   * @param updates List of accepted updates with deltas
   * @return Byte array of the new global model in NPZ format
   */
  public byte[] aggregateDeltas(String currentGlobalModelUri,
                                List<Update> updates) throws IOException {
    if (updates.isEmpty()) {
      throw new IllegalArgumentException("No updates to aggregate");
    }

    logger.info("Starting aggregation with {} updates", updates.size());

    // Load current global model
    byte[] globalModelBytes =
        storageService.loadArtifact(currentGlobalModelUri);
    Map<String, float[]> globalModel = parseNpz(globalModelBytes);

    // Calculate total samples
    long totalSamples = updates.stream().mapToLong(Update::getNumSamples).sum();

    if (totalSamples == 0) {
      throw new IllegalArgumentException("Total samples is zero");
    }

    logger.info("Total samples across all clients: {}", totalSamples);

    // Initialize weighted delta accumulator
    Map<String, float[]> weightedDeltaSum = new HashMap<>();
    for (String key : globalModel.keySet()) {
      weightedDeltaSum.put(key, new float[globalModel.get(key).length]);
    }

    // Accumulate weighted deltas
    for (Update update : updates) {
      byte[] deltaBytes = storageService.loadArtifact(update.getDeltaUri());
      Map<String, float[]> delta = parseNpz(deltaBytes);

      // Validate delta has same keys and shapes
      validateDeltaShape(globalModel, delta, update.getClientId().toString());

      double weight = (double)update.getNumSamples() / totalSamples;

      for (String key : delta.keySet()) {
        float[] deltaTensor = delta.get(key);
        float[] accumulatedDelta = weightedDeltaSum.get(key);

        for (int i = 0; i < deltaTensor.length; i++) {
          accumulatedDelta[i] += deltaTensor[i] * weight;
        }
      }
    }

    // Apply aggregated delta to global model
    Map<String, float[]> newGlobalModel = new HashMap<>();
    for (String key : globalModel.keySet()) {
      float[] currentWeights = globalModel.get(key);
      float[] avgDelta = weightedDeltaSum.get(key);
      float[] newWeights = new float[currentWeights.length];

      for (int i = 0; i < currentWeights.length; i++) {
        newWeights[i] = currentWeights[i] + avgDelta[i];
      }

      newGlobalModel.put(key, newWeights);
    }

    logger.info("Aggregation completed successfully");

    // Serialize to NPZ
    return serializeToNpz(newGlobalModel);
  }

  /**
   * Validate a delta against the current global model.
   *
   * @param currentGlobalModelUri URI of the current global model
   * @param deltaBytes Delta bytes in NPZ format
   * @param clientId Client identifier used for error messages
   */
  public void validateDelta(String currentGlobalModelUri, byte[] deltaBytes,
                            String clientId) throws IOException {
    if (deltaBytes == null || deltaBytes.length == 0) {
      throw new IllegalArgumentException("Delta payload is empty");
    }

    byte[] globalModelBytes =
        storageService.loadArtifact(currentGlobalModelUri);
    Map<String, float[]> globalModel = parseNpz(globalModelBytes);
    Map<String, float[]> delta = parseNpz(deltaBytes);

    validateDeltaShape(globalModel, delta, clientId);
  }

  /**
   * Parse NPZ file format (simplified - assumes float32 arrays).
   * NPZ is essentially a ZIP file containing .npy files.
   */
  private Map<String, float[]> parseNpz(byte[] npzBytes) throws IOException {
    Map<String, float[]> result = new HashMap<>();

    try (ZipInputStream zis =
             new ZipInputStream(new ByteArrayInputStream(npzBytes))) {
      ZipEntry entry;
      while ((entry = zis.getNextEntry()) != null) {
        String name = entry.getName();
        if (name.endsWith(".npy")) {
          // Remove .npy extension to get parameter name
          String paramName = name.substring(0, name.length() - 4);
          float[] array = parseNpy(zis);
          result.put(paramName, array);
        }
      }
    }

    return result;
  }

  /**
   * Parse a single NPY array from stream (simplified).
   * This is a basic implementation - production code should use a proper NPY
   * parser.
   */
  private float[] parseNpy(ZipInputStream zis) throws IOException {
    return NpyUtils.readFloat32Npy(zis);
  }

  /**
   * Serialize model to NPZ format (simplified).
   */
  private byte[] serializeToNpz(Map<String, float[]> model) throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();

    try (ZipOutputStream zos = new ZipOutputStream(baos)) {
      // Sort keys for deterministic output
      List<String> sortedKeys = new ArrayList<>(model.keySet());
      Collections.sort(sortedKeys);

      for (String key : sortedKeys) {
        ZipEntry entry = new ZipEntry(key + ".npy");
        zos.putNextEntry(entry);

        byte[] npyBytes = serializeToNpy(model.get(key));
        zos.write(npyBytes);
        zos.closeEntry();
      }
    }

    return baos.toByteArray();
  }

  /**
   * Serialize float array to NPY format (simplified).
   */
  private byte[] serializeToNpy(float[] array) {
    return NpyUtils.writeFloat32Npy(array);
  }

  /**
   * Validate that delta has the same structure as global model.
   */
  private void validateDeltaShape(Map<String, float[]> globalModel,
                                  Map<String, float[]> delta, String clientId) {
    if (!globalModel.keySet().equals(delta.keySet())) {
      throw new IllegalArgumentException(String.format(
          "Delta from client %s has mismatched keys. Expected: %s, Got: %s",
          clientId, globalModel.keySet(), delta.keySet()));
    }

    for (String key : globalModel.keySet()) {
      if (globalModel.get(key).length != delta.get(key).length) {
        throw new IllegalArgumentException(String.format(
            "Delta from client %s has mismatched shape for key '%s'. "
                + "Expected: %d, Got: %d",
            clientId, key, globalModel.get(key).length, delta.get(key).length));
      }
    }
  }
}
