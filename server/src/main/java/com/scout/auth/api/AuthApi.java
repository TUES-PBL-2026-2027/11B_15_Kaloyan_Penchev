package com.scout.auth.api;

import java.util.List;
import java.util.UUID;

public interface AuthApi {

	List<DigestSubscriber> findDigestSubscribers();

	boolean wantsDigest(UUID userId);

}
