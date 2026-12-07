package com.example.weighbridge.service;
import com.example.weighbridge.repository.DeviceAuthChallengeRepository;
import com.example.weighbridge.repository.SiteDeviceBindingRepository;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Service
public class DeviceAuthVerificationService {
    private final DesktopSyncAuthService authService;
    private final DeviceAuthChallengeRepository challengeRepository;
    private final SiteDeviceBindingRepository bindingRepository;
    private final DeviceSignatureVerifier signatureVerifier;
    public DeviceAuthVerificationService(DesktopSyncAuthService authService, DeviceAuthChallengeRepository challengeRepository, SiteDeviceBindingRepository bindingRepository, DeviceSignatureVerifier signatureVerifier) {
        this.authService=authService;
        this.challengeRepository=challengeRepository;
        this.bindingRepository=bindingRepository;
        this.signatureVerifier=signatureVerifier;
    }
    @Transactional
    public DesktopSyncAuthService.AuthenticatedSyncClient verify(String clientCode,String clientSecret,String databaseId,String challengeId,String signature) {
        if(challengeId==null) throw forbidden();
        if(!challengeId.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) throw forbidden();
        var client=authService.authenticate(clientCode,clientSecret);
        var challenge=challengeRepository.findByIdForUpdate(challengeId).orElseThrow(this::forbidden);
        if(challenge.isConsumed()) throw forbidden();
        if(!challenge.getExpiresAt().isAfter(Instant.now())) throw forbidden();
        if(!challenge.getClientId().equals(client.clientId())) throw forbidden();
        if(!challenge.getSiteId().equals(client.siteId())) throw forbidden();
        if(!challenge.getSourceDatabaseId().equals(databaseId)) throw forbidden();
        var binding=bindingRepository.findById(client.siteId()).orElseThrow(this::forbidden);
        if(!binding.getSourceDatabaseId().equals(databaseId)) throw forbidden();
        String payload="TAREX-SYNC-AUTH-V1:"+challenge.getId()+":"+challenge.getSiteId()+":"+databaseId+":"+challenge.getNonce();
        if(!signatureVerifier.verify(binding.getDevicePublicKey(),payload.getBytes(StandardCharsets.UTF_8),signature)) throw forbidden();
        if(!challenge.getExpiresAt().isAfter(Instant.now())) throw forbidden();
        challenge.consume();
        return client;
    }
    private ResponseStatusException forbidden(){return new ResponseStatusException(HttpStatus.FORBIDDEN,"Device authorization failed");}
}