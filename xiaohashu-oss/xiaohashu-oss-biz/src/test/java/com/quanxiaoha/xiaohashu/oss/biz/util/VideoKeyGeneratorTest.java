package com.quanxiaoha.xiaohashu.oss.biz.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VideoKeyGeneratorTest {

    private final VideoKeyGenerator generator = new VideoKeyGenerator();

    @Test
    void generates_non_blank_key() {
        assertThat(generator.generate(1L)).isNotBlank();
    }

    @Test
    void prefixes_key_with_v() {
        assertThat(generator.generate(1L)).startsWith("v_");
    }

    @Test
    void generates_unique_keys() {
        assertThat(generator.generate(1L)).isNotEqualTo(generator.generate(1L));
    }
}
