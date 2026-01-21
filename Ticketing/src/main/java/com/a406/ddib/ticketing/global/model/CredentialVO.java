package com.a406.ddib.ticketing.global.model;

import com.a406.ddib.ticketing.domain.queue.model.enums.Provider;
import java.util.Date;

public class CredentialVO {
    Long credentialId;
    String userId;
    Provider provider;
    String providerUId;
    Date createAt;
}
