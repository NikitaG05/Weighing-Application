package com.example.weighbridge.repository;
import com.example.weighbridge.model.DeviceAuthChallenge;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface DeviceAuthChallengeRepository extends JpaRepository<DeviceAuthChallenge,String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM DeviceAuthChallenge c WHERE c.id = :id")
    Optional<DeviceAuthChallenge> findByIdForUpdate(@Param("id") String id);
}