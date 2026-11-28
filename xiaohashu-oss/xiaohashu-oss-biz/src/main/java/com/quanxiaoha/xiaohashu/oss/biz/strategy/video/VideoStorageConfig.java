package com.quanxiaoha.xiaohashu.oss.biz.strategy.video;

import com.aliyun.oss.OSS;
import com.quanxiaoha.xiaohashu.oss.biz.config.MinioProperties;
import com.quanxiaoha.xiaohashu.oss.biz.config.MpsProperties;
import com.quanxiaoha.xiaohashu.oss.biz.mps.MpsClient;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl.AliyunMpsVideoStorageStrategy;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl.MinioVideoStorageStrategy;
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
    public VideoStorageStrategy aliyunMpsVideoStorageStrategy(
            MpsClient mpsClient,
            MpsProperties mpsProperties,
            @Qualifier("mpsOssClient") OSS mpsOssClient) {
        return new AliyunMpsVideoStorageStrategy(mpsClient, mpsProperties, mpsOssClient);
    }

    @Bean
    @Primary
    public VideoStorageStrategy videoStorageStrategy(
            @Value("${storage.type:minio}") String storageType,
            @Qualifier("minioVideoStorageStrategy") VideoStorageStrategy minioVideoStorageStrategy,
            @Qualifier("aliyunMpsVideoStorageStrategy") VideoStorageStrategy aliyunMpsVideoStorageStrategy) {
        return new VideoStorageStrategyFactory(storageType,
                minioVideoStorageStrategy,
                aliyunMpsVideoStorageStrategy).getStrategy();
    }
}
