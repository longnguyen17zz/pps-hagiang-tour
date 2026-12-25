package vn.hagiang.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The limits are per address and minute. */
@ConfigurationProperties("public-api")
record PublicApiProperties(String internalSecret, int readsPerMinute, int searchPerMinute, int photosPerMinute) {
}
