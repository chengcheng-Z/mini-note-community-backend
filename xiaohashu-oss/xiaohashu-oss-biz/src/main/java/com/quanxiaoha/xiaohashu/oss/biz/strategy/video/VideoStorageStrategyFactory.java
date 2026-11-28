package com.quanxiaoha.xiaohashu.oss.biz.strategy.video;

/**
 * @description: 视频存储策略选择
 **/
public class VideoStorageStrategyFactory {

    public static final String MINIO = "minio";
    public static final String ALIYUN_MPS = "aliyun-mps";

    private final String storageType;
    private final VideoStorageStrategy minioStrategy;
    private final VideoStorageStrategy mpsStrategy;

    public VideoStorageStrategyFactory(String storageType,
                                       VideoStorageStrategy minioStrategy,
                                       VideoStorageStrategy mpsStrategy) {
        this.storageType = storageType;
        this.minioStrategy = minioStrategy;
        this.mpsStrategy = mpsStrategy;
    }

    public VideoStorageStrategy getStrategy() {
        if (MINIO.equals(storageType)) {
            return minioStrategy;
        }
        if (ALIYUN_MPS.equals(storageType)) {
            return mpsStrategy;
        }
        throw new IllegalArgumentException("不可用的视频存储类型: " + storageType);
    }
}
