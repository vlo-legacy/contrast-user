package vn.f19.contrast.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.f19.contrast.entity.UserDevice;

@Repository
public interface UserDeviceRepository extends JpaRepository<UserDevice, Long> {
    
    Optional<UserDevice> findByUserIdAndDeviceId(String userId, String deviceId);
    
    List<UserDevice> findByUserId(String userId);

    void deleteByUserId(String userId);
    
    List<UserDevice> findByUserIdAndActive(String userId, boolean active);
} 