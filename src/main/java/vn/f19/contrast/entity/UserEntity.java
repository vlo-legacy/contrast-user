package vn.f19.contrast.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Immutable;

import java.time.LocalDate;
import java.util.Date;

@Setter
@Getter
@Table(name = "user_entity")
@Entity
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Immutable // Mark entity as read-only to prevent Hibernate from modifying the table
public class UserEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;
    
    @Column(name = "username", updatable = false)
    private String userName;
    
    @Column(name = "first_name", updatable = false)
    private String firstName;
    
    @Column(name = "last_name", updatable = false)
    private String lastName;
    
    @Column(name = "email", updatable = false)
    private String email;
    
    @Column(name = "enabled", updatable = false)
    private Boolean enabled;
    
    @Column(name = "email_verified", updatable = false)
    private Boolean emailVerified;
    
    @Column(name = "created_timestamp", updatable = false)
    private Long createdTimestamp;
    
    @Column(name = "realm_id", updatable = false)
    private String realmId;
    
    @Column(name = "not_before", updatable = false)
    private Long notBefore;
    
    @Column(name = "service_account_client_link", updatable = false)
    private String serviceAccountClientLink;
    
    @Column(name = "federation_link", updatable = false)
    private String federationLink;
    
    // Fields that will be populated from user_attribute table
    @Transient
    private String phoneNumber;
    
    @Transient
    private String occupation;
    
    @Transient
    private LocalDate dateOfBirth;
    
    @Transient
    private String gender;
    
    @Transient
    private String fullName;
    
    // Helper method to set first and last name from fullName
    public void setFullName(String fullName) {
        this.fullName = fullName;
        if (fullName != null && !fullName.isEmpty()) {
            String[] names = fullName.split(" ", 2);
            if (names.length > 0) {
                this.firstName = names[0];
                if (names.length > 1) {
                    this.lastName = names[1];
                }
            }
        }
    }
    
    public String getFullName() {
        if (this.fullName != null) {
            return this.fullName;
        }
        
        if (firstName != null && lastName != null) {
            return firstName + " " + lastName;
        } else if (firstName != null) {
            return firstName;
        } else if (lastName != null) {
            return lastName;
        }
        return "";
    }
} 