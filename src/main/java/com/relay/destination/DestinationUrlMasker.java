package com.relay.destination;

import java.net.URI;
import java.net.URISyntaxException;

public final class DestinationUrlMasker {

    private static final String MASKED = "***";

    private DestinationUrlMasker() {
    }

    // Keeps only scheme, host and port. Never logs or returns the original on failure.
    public static String mask(String url) {
        if (url == null) {
            return MASKED;
        }

        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            String host = uri.getHost();

            if (scheme == null || host == null) {
                return MASKED;
            }

            String port = uri.getPort() == -1 ? "" : ":" + uri.getPort();

            return scheme + "://" + host + port + "/" + MASKED;
        } catch (URISyntaxException ex) {
            return MASKED;
        }
    }
}