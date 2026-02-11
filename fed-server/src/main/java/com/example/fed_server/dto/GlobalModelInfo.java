package com.example.fed_server.dto;

public class GlobalModelInfo {

  private String format;
  private String hash;
  private String downloadUrl;

  public GlobalModelInfo() {}

  public GlobalModelInfo(String format, String hash, String downloadUrl) {
    this.format = format;
    this.hash = hash;
    this.downloadUrl = downloadUrl;
  }

  public String getFormat() { return format; }

  public void setFormat(String format) { this.format = format; }

  public String getHash() { return hash; }

  public void setHash(String hash) { this.hash = hash; }

  public String getDownloadUrl() { return downloadUrl; }

  public void setDownloadUrl(String downloadUrl) {
    this.downloadUrl = downloadUrl;
  }
}
