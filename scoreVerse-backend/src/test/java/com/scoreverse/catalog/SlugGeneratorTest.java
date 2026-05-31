package com.scoreverse.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.scoreverse.catalog.application.SlugGenerator;
import org.junit.jupiter.api.Test;

class SlugGeneratorTest {

    @Test
    void slugifiesTitle() {
        assertThat(SlugGenerator.fromTitle("Moonlight Sonata Op. 27"))
                .isEqualTo("moonlight-sonata-op-27");
    }

    @Test
    void ensureUniqueAppendsSuffix() {
        assertThat(SlugGenerator.ensureUnique("moonlight", 2))
                .isEqualTo("moonlight-2");
    }
}
