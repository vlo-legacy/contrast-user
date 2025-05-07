package vn.f19.contrast.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "user_attribute")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Immutable // Mark as read-only
public class UserAttribute {
    
    @Id
    @Column(name = "id")
    private String id; // Use String instead of Long to match Keycloak's schema
    
    @Column(name = "name", updatable = false)
    private String name;
    
    @Column(name = "value", updatable = false)
    private String value;
    
    @Column(name = "user_id", updatable = false)
    private String userId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", insertable = false, updatable = false)
    private UserEntity user;
}