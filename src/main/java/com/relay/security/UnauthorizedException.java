package com.relay.security;

public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException() {
        super("Missing or invalid admin key");
    }
}