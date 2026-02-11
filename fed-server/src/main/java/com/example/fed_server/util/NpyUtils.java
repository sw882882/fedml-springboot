package com.example.fed_server.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public final class NpyUtils {

  private static final byte[] MAGIC =
      new byte[] {(byte)0x93, 'N', 'U', 'M', 'P', 'Y'};
  private static final byte VERSION_MAJOR = 1;
  private static final byte VERSION_MINOR = 0;

  private NpyUtils() {}

  public static byte[] writeFloat32Npy(float[] array) {
    String header = String.format(
        "{'descr': '<f4', 'fortran_order': False, 'shape': (%d,), }",
        array.length);

    byte[] headerBytes = header.getBytes(StandardCharsets.US_ASCII);

    int preambleLen = MAGIC.length + 2 + 2; // magic + version + header length
    int headerLen = headerBytes.length + 1; // + newline
    int padding = (16 - ((preambleLen + headerLen) % 16)) % 16;

    int totalHeaderLen = headerBytes.length + padding + 1;

    ByteBuffer buffer =
        ByteBuffer.allocate(preambleLen + totalHeaderLen + array.length * 4)
            .order(ByteOrder.LITTLE_ENDIAN);

    buffer.put(MAGIC);
    buffer.put(VERSION_MAJOR);
    buffer.put(VERSION_MINOR);
    buffer.putShort((short)totalHeaderLen);

    buffer.put(headerBytes);
    for (int i = 0; i < padding; i++) {
      buffer.put((byte)' ');
    }
    buffer.put((byte)'\n');

    for (float v : array) {
      buffer.putFloat(v);
    }

    return buffer.array();
  }

  public static float[] readFloat32Npy(InputStream input) throws IOException {
    byte[] magic = input.readNBytes(MAGIC.length);
    if (magic.length != MAGIC.length) {
      throw new IOException("Invalid NPY: missing magic header");
    }

    int major = input.read();
    int minor = input.read();
    if (major != VERSION_MAJOR || minor != VERSION_MINOR) {
      throw new IOException("Unsupported NPY version: " + major + "." + minor);
    }

    byte[] headerLenBytes = input.readNBytes(2);
    if (headerLenBytes.length != 2) {
      throw new IOException("Invalid NPY: missing header length");
    }

    int headerLen = ByteBuffer.wrap(headerLenBytes)
                        .order(ByteOrder.LITTLE_ENDIAN)
                        .getShort() &
                    0xFFFF;

    byte[] header = input.readNBytes(headerLen);
    if (header.length != headerLen) {
      throw new IOException("Invalid NPY: incomplete header");
    }

    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    byte[] buffer = new byte[4096];
    int bytesRead;
    while ((bytesRead = input.read(buffer)) != -1) {
      baos.write(buffer, 0, bytesRead);
    }

    byte[] arrayBytes = baos.toByteArray();
    if (arrayBytes.length % 4 != 0) {
      throw new IOException("Invalid NPY: byte length not divisible by 4");
    }

    ByteBuffer bb = ByteBuffer.wrap(arrayBytes).order(ByteOrder.LITTLE_ENDIAN);
    float[] result = new float[arrayBytes.length / 4];
    for (int i = 0; i < result.length; i++) {
      result[i] = bb.getFloat();
    }

    return result;
  }
}
