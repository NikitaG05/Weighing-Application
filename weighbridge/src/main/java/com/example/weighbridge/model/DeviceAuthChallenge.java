package com.example.weighbridge.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity
@Table(name="device_auth_challenges", indexes={@Index(name="idx_device_challenge_expiry",columnList="expires_at")})
public class DeviceAuthChallenge {
    @Id
    @Column(length=36, nullable=false, updatable=false)
    private String id;
    @Column(name="client_id",nullable=false,updatable=false)
    private Long clientId;
    @Column(name="site_id",nullable=false,updatable=false)
    private Long siteId;
    @Column(length=64,nullable=false,updatable=false)
    private String nonce;
    @Column(name="source_database_id",length=36,nullable=false,updatable=false)
    private String sourceDatabaseId;
    @Column(name="expires_at",nullable=false,updatable=false)
    private Instant expiresAt;
    @Column(nullable=false)
    private boolean consumed;
    protected DeviceAuthChallenge() {}
    public DeviceAuthChallenge(String id, Long clientId, Long siteId, String nonce, String sourceDatabaseId, Instant expiresAt) {
        this.id=id;
        this.clientId=clientId;
        this.siteId=siteId;
        this.nonce=nonce;
        this.sourceDatabaseId=sourceDatabaseId;
        this.expiresAt=expiresAt;
        this.consumed=false;
    }
    public String getId(){return id;}
    public Long getClientId(){return clientId;}
    public Long getSiteId(){return siteId;}
    public String getNonce(){return nonce;}
    public String getSourceDatabaseId(){return sourceDatabaseId;}
    public Instant getExpiresAt(){return expiresAt;}
    public boolean isConsumed(){return consumed;}
    public void consume(){this.consumed=true;}
}