package com.quanxiaoha.xiaohashu.oss.biz.strategy.video;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class VideoStorageStrategyFactoryTest {

    private final VideoStorageStrategy minio = mock(VideoStorageStrategy.class);
    private final VideoStorageStrategy mps = mock(VideoStorageStrategy.class);

    @Test
    void returns_minio_strategy_when_type_is_minio() {
        VideoStorageStrategy strategy = new VideoStorageStrategyFactory("minio", minio, mps).getStrategy();

        assertThat(strategy).isSameAs(minio);
    }

    @Test
    void returns_mps_strategy_when_type_is_aliyun_mps() {
        VideoStorageStrategy strategy = new VideoStorageStrategyFactory("aliyun-mps", minio, mps).getStrategy();

        assertThat(strategy).isSameAs(mps);
    }

    @Test
    void rejects_vod_type_after_vod_is_disabled() {
        VideoStorageStrategyFactory factory = new VideoStorageStrategyFactory("aliyun-vod", minio, mps);

        assertThatThrownBy(factory::getStrategy)
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejects_unsupported_type() {
        VideoStorageStrategyFactory factory = new VideoStorageStrategyFactory("oss", minio, mps);

        assertThatThrownBy(factory::getStrategy)
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejects_blank_type() {
        VideoStorageStrategyFactory factory = new VideoStorageStrategyFactory(" ", minio, mps);

        assertThatThrownBy(factory::getStrategy)
                .isInstanceOf(IllegalArgumentException.class);
    }
}
