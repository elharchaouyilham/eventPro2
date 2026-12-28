package com.example.eventPro2.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** Secret  Key + dure . */
    private String secret;

    private long accessTokenExpirationMs = 900_000;

    private long refreshTokenExpirationMs = 604_800_000;
}
