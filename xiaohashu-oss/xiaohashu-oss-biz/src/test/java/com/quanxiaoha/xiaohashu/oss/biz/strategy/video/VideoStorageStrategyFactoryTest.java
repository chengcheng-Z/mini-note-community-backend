package com.quanxiaoha.xiaohashu.oss.biz.strategy.video;

import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl.AliyunVodVideoStorageStrategy;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl.MinioVideoStorageStrategy;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class VideoStorageStrategyFactoryTest {

    private final VideoStorageStrategy minio = mock(VideoStorageStrategy.class);
    private final VideoStorageStrategy aliyunVod = mock(VideoStorageStrategy.class);

    @Test
    void returns_minio_strategy_when_type_is_minio() {
        VideoStorageStrategy strategy = new VideoStorageStrategyFactory("minio", minio, aliyunVod).getStrategy();

        assertThat(strategy).isSameAs(minio);
    }

    @Test
    void returns_vod_strategy_when_type_is_aliyun() {
        VideoStorageStrategy strategy = new VideoStorageStrategyFactory("aliyun", minio, aliyunVod).getStrategy();

        assertThat(strategy).isSameAs(aliyunVod);
    }

    @Test
    void returns_vod_strategy_when_type_is_aliyun_vod() {
        VideoStorageStrategy strategy = new VideoStorageStrategyFactory("aliyun-vod", minio, aliyunVod).getStrategy();

        assertThat(strategy).isSameAs(aliyunVod);
    }

    @Test
    void rejects_unsupported_type() {
        VideoStorageStrategyFactory factory = new VideoStorageStrategyFactory("oss", minio, aliyunVod);

        assertThatThrownBy(factory::getStrategy)
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejects_blank_type() {
        VideoStorageStrategyFactory factory = new VideoStorageStrategyFactory(" ", minio, aliyunVod);

        assertThatThrownBy(factory::getStrategy)
                .isInstanceOf(IllegalArgumentException.class);
    }
}
