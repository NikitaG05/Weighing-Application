package com.example.weighbridge.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity
@Table(name = "site_device_bindings")
public class SiteDeviceBinding {
    @Id
    @Column(name = "site_id", nullable = false, updatable = false)
    private Long siteId;
    @Column(name = "device_id", nullable = false, updatable = false, length = 128)
    private String deviceId;
    @Column(name = "device_public_key", nullable = false, updatable = false, length = 4096)
    private String devicePublicKey;
    @Column(name = "source_database_id", nullable = false, updatable = false, length = 36)
    private String sourceDatabaseId;
    @Column(name = "bound_at", nullable = false, updatable = false)
    private Instant boundAt;
    protected SiteDeviceBinding() {}
    public SiteDeviceBinding(Long siteId, String deviceId, String devicePublicKey, String sourceDatabaseId) {
        this.siteId = siteId;
        this.deviceId = deviceId;
        this.devicePublicKey = devicePublicKey;
        this.sourceDatabaseId = sourceDatabaseId;
        this.boundAt = Instant.now();
    }
    public Long getSiteId() { return siteId; }
    public String getDeviceId() { return deviceId; }
    public String getDevicePublicKey() { return devicePublicKey; }
    public String getSourceDatabaseId() { return sourceDatabaseId; }
    public Instant getBoundAt() { return boundAt; }
}