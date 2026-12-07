package com.example.weighbridge.service;
import com.example.weighbridge.model.SiteDeviceBinding;
import com.example.weighbridge.repository.SiteDeviceBindingRepository;
import com.example.weighbridge.repository.SiteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Service
public class SiteDeviceBindingService {
    private final SiteDeviceBindingRepository bindingRepository;
    private final SiteRepository siteRepository;
    public SiteDeviceBindingService(SiteDeviceBindingRepository bindingRepository, SiteRepository siteRepository) {
        this.bindingRepository = bindingRepository;
        this.siteRepository = siteRepository;
    }
    @Transactional
    public void registerApprovedDevice(Long siteId, String deviceId, String publicKey, String databaseId) {
        if (siteId == null) throw forbidden();
        if (siteId <= 0) throw forbidden();
        if (deviceId == null || deviceId.isBlank() || deviceId.length() > 128) throw forbidden();
        if (publicKey == null || publicKey.isBlank() || publicKey.length() > 4096) throw forbidden();
        if (databaseId == null || !databaseId.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) throw forbidden();
        siteRepository.findByIdForUpdate(siteId).orElseThrow(this::forbidden);
        var existing = bindingRepository.findById(siteId);
        if (existing.isPresent()) {
            verifyBinding(existing.get(), deviceId, publicKey, databaseId);
            return;
        }
        bindingRepository.saveAndFlush(new SiteDeviceBinding(siteId, deviceId, publicKey, databaseId));
    }
    private void verifyBinding(SiteDeviceBinding binding, String deviceId, String publicKey, String databaseId) {
        if (!binding.getDeviceId().equals(deviceId)) throw forbidden();
        if (!binding.getDevicePublicKey().equals(publicKey)) throw forbidden();
        if (!binding.getSourceDatabaseId().equals(databaseId)) throw forbidden();
    }
    private ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "Site device authorization failed");
    }
}