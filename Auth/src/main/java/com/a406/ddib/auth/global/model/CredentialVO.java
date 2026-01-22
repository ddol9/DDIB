package com.a406.ddib.auth.global.model;

import com.a406.ddib.auth.global.enums.Provider;
import java.util.Date;

public class CredentialVO {
    Long credentialId;
    String userId;
    Provider provider;
    String providerUId;
    Date createAt;
}
