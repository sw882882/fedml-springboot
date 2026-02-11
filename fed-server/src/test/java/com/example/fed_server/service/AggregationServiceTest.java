package com.example.fed_server.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.fed_server.entity.Update;
import com.example.fed_server.util.NpyUtils;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

public class AggregationServiceTest {

  @Test
  void aggregateDeltasComputesWeightedAverage() throws IOException {
    InMemoryStorageService storage = new InMemoryStorageService();
    AggregationService service = new AggregationService(storage);

    Map<String, float[]> global = new HashMap<>();
    global.put("w", new float[] {1.0f, 2.0f});

    Map<String, float[]> delta1 = new HashMap<>();
    delta1.put("w", new float[] {0.5f, -0.5f});

    Map<String, float[]> delta2 = new HashMap<>();
    delta2.put("w", new float[] {1.0f, 1.0f});

    storage.put("global.npz", createNpz(global));
    storage.put("delta1.npz", createNpz(delta1));
    storage.put("delta2.npz", createNpz(delta2));

    Update update1 = new Update(1, UUID.randomUUID(), 2);
    update1.setDeltaUri("delta1.npz");

    Update update2 = new Update(1, UUID.randomUUID(), 1);
    update2.setDeltaUri("delta2.npz");

    List<Update> updates = List.of(update1, update2);

    byte[] resultBytes = service.aggregateDeltas("global.npz", updates);
    Map<String, float[]> result = parseNpz(resultBytes);

    float[] aggregated = result.get("w");
    assertEquals(1.6667f, aggregated[0], 1e-3f);
    assertEquals(2.0f, aggregated[1], 1e-3f);
  }

  private static byte[] createNpz(Map<String, float[]> arrays)
      throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();

    try (ZipOutputStream zos = new ZipOutputStream(baos)) {
      List<String> keys = new ArrayList<>(arrays.keySet());
      Collections.sort(keys);

      for (String key : keys) {
        ZipEntry entry = new ZipEntry(key + ".npy");
        zos.putNextEntry(entry);
        zos.write(createNpy(arrays.get(key)));
        zos.closeEntry();
      }
    }

    return baos.toByteArray();
  }

  private static byte[] createNpy(float[] array) {
    return NpyUtils.writeFloat32Npy(array);
  }

  private static Map<String, float[]> parseNpz(byte[] npzBytes)
      throws IOException {
    Map<String, float[]> result = new HashMap<>();

    try (ZipInputStream zis =
             new ZipInputStream(new ByteArrayInputStream(npzBytes))) {
      ZipEntry entry;
      while ((entry = zis.getNextEntry()) != null) {
        String name = entry.getName();
        if (name.endsWith(".npy")) {
          String paramName = name.substring(0, name.length() - 4);
          float[] array = parseNpy(zis);
          result.put(paramName, array);
        }
      }
    }

    return result;
  }

  private static float[] parseNpy(ZipInputStream zis) throws IOException {
    return NpyUtils.readFloat32Npy(zis);
  }

  private static class InMemoryStorageService extends StorageService {

    private final Map<String, byte[]> store = new HashMap<>();

    void put(String uri, byte[] data) { store.put(uri, data); }

    @Override
    public byte[] loadArtifact(String relativeUri) throws IOException {
      byte[] data = store.get(relativeUri);
      if (data == null) {
        throw new IOException("Artifact not found: " + relativeUri);
      }
      return data;
    }
  }
}
