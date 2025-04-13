package vn.f19.contrast.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_devices")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDevice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String userId;
    
    @Column(nullable = false)
    private String deviceId;
    
    @Column(nullable = true)
    private String fcmToken;
    
    @Column(nullable = false)
    private String platform;
    
    @Column(nullable = false)
    private LocalDateTime lastLoginDate;
    
    @Column(nullable = false)
    private boolean active;
    
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
    @Column
    private LocalDateTime updatedAt;
} 