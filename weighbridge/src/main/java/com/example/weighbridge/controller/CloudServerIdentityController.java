package com.example.weighbridge.controller;

import com.example.weighbridge.service.CloudServerIdentityService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/server-identity")
public class CloudServerIdentityController {

    private final CloudServerIdentityService identityService;

    public CloudServerIdentityController(
            CloudServerIdentityService identityService) {

        this.identityService = identityService;
    }

    @PostMapping("/challenge")
    public ResponseEntity<?> challenge(
            @RequestBody ChallengeRequest request) {

        if (request == null ||
                request.nonce() == null ||
                !request.nonce().matches("[a-f0-9]{64}")) {

            return ResponseEntity.badRequest()
                    .cacheControl(CacheControl.noStore())
                    .build();
        }

        try {
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .body(identityService.signChallenge(
                            request.nonce()));

        } catch (Exception ex) {
            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .cacheControl(CacheControl.noStore())
                    .build();
        }
    }

    public record ChallengeRequest(String nonce) {
    }
}