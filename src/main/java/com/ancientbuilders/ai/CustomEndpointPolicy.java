package com.ancientbuilders.ai;

import java.net.URI;
import java.util.Locale;

/** Validates custom model URLs before sending dialogue or optional bearer credentials. */
public final class CustomEndpointPolicy {
    private CustomEndpointPolicy() {}

    public static URI parse(String rawEndpoint) {
        if (rawEndpoint == null || rawEndpoint.isBlank()) {
            throw new IllegalArgumentException("Custom endpoint is empty");
        }
        URI uri;
        try {
            uri = URI.create(rawEndpoint.strip());
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException("Custom endpoint is not a valid URI", invalid);
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException("Custom endpoint must use HTTP or HTTPS");
        }
        if (host == null || host.isBlank() || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Custom endpoint must have a host and cannot embed credentials");
        }
        if ("http".equalsIgnoreCase(scheme) && !isLoopback(host)) {
            throw new IllegalArgumentException("Unencrypted HTTP is permitted only for localhost inference servers; use HTTPS remotely");
        }
        return uri;
    }

    private static boolean isLoopback(String rawHost) {
        String host = rawHost.toLowerCase(Locale.ROOT);
        return host.equals("localhost") || host.equals("127.0.0.1") || host.equals("::1")
                || host.equals("[::1]");
    }
}
