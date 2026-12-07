package com.example.weighbridge.service;
import com.example.weighbridge.model.DeviceAuthChallenge;
import com.example.weighbridge.repository.DeviceAuthChallengeRepository;
import com.example.weighbridge.repository.SiteDeviceBindingRepository;
import jakarta.persistence.EntityManager;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Service
public class DeviceAuthChallengeService {
    private final DesktopSyncAuthService authService;
    private final SiteDeviceBindingRepository bindingRepository;
    private final DeviceAuthChallengeRepository challengeRepository;
    private final EntityManager entityManager;
    private final SecureRandom random = new SecureRandom();
    public DeviceAuthChallengeService(DesktopSyncAuthService authService, SiteDeviceBindingRepository bindingRepository, DeviceAuthChallengeRepository challengeRepository, EntityManager entityManager) {
        this.authService=authService;
        this.bindingRepository=bindingRepository;
        this.challengeRepository=challengeRepository;
        this.entityManager=entityManager;
    }
    @Transactional
    public ChallengeResponse createChallenge(String clientCode, String clientSecret, String databaseId) {
        var client=authService.authenticate(clientCode,clientSecret);
        var binding=bindingRepository.findById(client.siteId()).orElseThrow(this::forbidden);
        if (!binding.getSourceDatabaseId().equals(databaseId)) throw forbidden();
        byte[] bytes=new byte[32];
        random.nextBytes(bytes);
        String nonce=Base64.getEncoder().encodeToString(bytes);
        String id=UUID.randomUUID().toString();
        Instant expiresAt=Instant.now().plusSeconds(120);
        entityManager.persist(new DeviceAuthChallenge(id,client.clientId(),client.siteId(),nonce,databaseId,expiresAt));
        return new ChallengeResponse(id,nonce,client.siteId(),expiresAt);
    }
    public record ChallengeResponse(String challengeId,String nonce,Long siteId,Instant expiresAt) {}
    private ResponseStatusException forbidden(){return new ResponseStatusException(HttpStatus.FORBIDDEN,"Device authorization failed");}
}