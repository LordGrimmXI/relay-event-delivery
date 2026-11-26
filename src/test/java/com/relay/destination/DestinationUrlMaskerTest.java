package com.relay.destination;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DestinationUrlMaskerTest {

    @Test
    void secretPathIsHidden() {
        String masked = DestinationUrlMasker.mask("https://example.com/hooks/SECRET-TOKEN-123");

        assertThat(masked).isEqualTo("https://example.com/***");
        assertThat(masked).doesNotContain("SECRET");
    }

    @Test
    void portIsKept() {
        assertThat(DestinationUrlMasker.mask("http://127.0.0.1:9000/ok"))
                .isEqualTo("http://127.0.0.1:9000/***");
    }

    @Test
    void secretQueryIsHidden() {
        String masked = DestinationUrlMasker.mask("https://example.com/hook?token=SECRET");

        assertThat(masked).isEqualTo("https://example.com/***");
        assertThat(masked).doesNotContain("SECRET");
    }

    @Test
    void userInfoIsDropped() {
        String masked = DestinationUrlMasker.mask("https://user:SECRET@example.com/hook");

        assertThat(masked).isEqualTo("https://example.com/***");
        assertThat(masked).doesNotContain("SECRET");
    }

    @Test
    void unparseableInputIsFullyMasked() {
        assertThat(DestinationUrlMasker.mask("not a url at all")).isEqualTo("***");
    }

    @Test
    void relativePathWithoutHostIsFullyMasked() {
        assertThat(DestinationUrlMasker.mask("/just/a/SECRET/path")).isEqualTo("***");
    }

    @Test
    void nullIsFullyMasked() {
        assertThat(DestinationUrlMasker.mask(null)).isEqualTo("***");
    }
}