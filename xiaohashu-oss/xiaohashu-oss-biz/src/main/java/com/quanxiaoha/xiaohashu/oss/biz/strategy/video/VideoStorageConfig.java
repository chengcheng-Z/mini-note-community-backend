package com.quanxiaoha.xiaohashu.oss.biz.strategy.video;

import com.quanxiaoha.xiaohashu.oss.biz.config.MinioProperties;
import com.quanxiaoha.xiaohashu.oss.biz.config.VodProperties;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl.AliyunVodVideoStorageStrategy;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl.MinioVideoStorageStrategy;
import com.quanxiaoha.xiaohashu.oss.biz.vod.VodClient;
import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * @description: 视频存储策略装配
 **/
@Configuration
public class VideoStorageConfig {

    @Bean
    public VideoStorageStrategy minioVideoStorageStrategy(
            @Qualifier("minioClient") MinioClient minioClient,
            @Qualifier("minioPresignClient") MinioClient minioPresignClient,
            MinioProperties minioProperties) {
        return new MinioVideoStorageStrategy(minioClient, minioPresignClient, minioProperties);
    }

    @Bean
    public VideoStorageStrategy aliyunVodVideoStorageStrategy(VodClient vodClient,
                                                              VodProperties vodProperties) {
        return new AliyunVodVideoStorageStrategy(vodClient, vodProperties);
    }

    @Bean
    @Primary
    public VideoStorageStrategy videoStorageStrategy(
            @Value("${storage.type:minio}") String storageType,
            @Qualifier("minioVideoStorageStrategy") VideoStorageStrategy minioVideoStorageStrategy,
            @Qualifier("aliyunVodVideoStorageStrategy") VideoStorageStrategy aliyunVodVideoStorageStrategy) {
        return new VideoStorageStrategyFactory(storageType,
                minioVideoStorageStrategy,
                aliyunVodVideoStorageStrategy).getStrategy();
    }
}
