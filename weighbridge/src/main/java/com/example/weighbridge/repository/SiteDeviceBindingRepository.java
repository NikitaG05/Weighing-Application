package com.example.weighbridge.repository;
import com.example.weighbridge.model.SiteDeviceBinding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
@Repository
public interface SiteDeviceBindingRepository extends JpaRepository<SiteDeviceBinding, Long> {
}