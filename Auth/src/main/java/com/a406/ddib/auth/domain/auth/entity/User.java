package com.a406.ddib.auth.domain.auth.entity;

import com.a406.ddib.auth.global.enums.Role;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "user")
@Getter
@NoArgsConstructor
public class User {

    @Id
    @Column(name = "user_id", length = 255)
    private String userId;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(name = "phone_number", length = 255)
    private String phoneNumber;

    @Column(length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(length = 10, nullable = false)
    private Role role;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<Credential> credentials = new ArrayList<>();

    @Builder
    public User(String userId, String email, String name, Role role, String phoneNumber) {
        this.userId = userId;
        this.email = email;
        this.name = name;
        this.role = role;
        this.phoneNumber = phoneNumber;
    }

    public void updateName(String nickname) {
        if (nickname == null || nickname.isBlank()) {
            throw new IllegalArgumentException("닉네임은 필수 입력 값입니다.");
        }
        this.name = nickname;
    }
}