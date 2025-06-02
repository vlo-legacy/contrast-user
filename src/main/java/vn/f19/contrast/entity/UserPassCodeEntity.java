package vn.f19.contrast.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_pass_code")
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class UserPassCodeEntity extends Audit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String userId;

    @Column(name = "passcode")
    private String passcode;

    @Column(name = "avatar_url")
    private String avatarUrl;
}
