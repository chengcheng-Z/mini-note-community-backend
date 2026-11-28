package com.quanxiaoha.xiaohashu.oss.biz.strategy.video;

/**
 * @description: 视频存储策略选择
 **/
public class VideoStorageStrategyFactory {

    public static final String MINIO = "minio";
    public static final String ALIYUN = "aliyun";
    public static final String ALIYUN_VOD = "aliyun-vod";

    private final String storageType;
    private final VideoStorageStrategy minioStrategy;
    private final VideoStorageStrategy aliyunVodStrategy;

    public VideoStorageStrategyFactory(String storageType,
                                       VideoStorageStrategy minioStrategy,
                                       VideoStorageStrategy aliyunVodStrategy) {
        this.storageType = storageType;
        this.minioStrategy = minioStrategy;
        this.aliyunVodStrategy = aliyunVodStrategy;
    }

    public VideoStorageStrategy getStrategy() {
        if (MINIO.equals(storageType)) {
            return minioStrategy;
        }
        if (ALIYUN.equals(storageType) || ALIYUN_VOD.equals(storageType)) {
            return aliyunVodStrategy;
        }
        throw new IllegalArgumentException("不可用的视频存储类型: " + storageType);
    }
}
