package com.a406.ddib.auth.domain.auth.repository;

import com.a406.ddib.auth.domain.auth.entity.Credential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface CredentialRepository extends JpaRepository<Credential, Long> {
    // 특정 공급자(구글, 카카오 등)의 고유 식별값으로 연동 정보 조회
    Optional<Credential> findByProviderAndProviderUid(String provider, String providerUid);

    // 특정 사용자의 모든 연동 정보 조회
    java.util.List<Credential> findByUser_UserId(String userId);
}