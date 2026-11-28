package com.quanxiaoha.xiaohashu.oss.biz.config;

import com.aliyun.ice20201109.Client;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.teaopenapi.models.Config;
import com.google.common.base.Preconditions;
import com.quanxiaoha.xiaohashu.oss.biz.ice.AliyunIceClient;
import com.quanxiaoha.xiaohashu.oss.biz.ice.IceClient;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @description: 阿里云 IMS/ICE 与 OSS 客户端装配
 **/
@Configuration
public class MpsClientConfig {

    @Bean("iceClient")
    public IceClient iceClient(MpsProperties properties,
                               @Value("${storage.type:minio}") String storageType) throws Exception {
        if ("aliyun-mps".equals(storageType)) {
            Preconditions.checkArgument(StringUtils.isNotBlank(properties.getAccessKeyId())
                    && !"disabled".equals(properties.getAccessKeyId()), "请配置 aliyun.mps.access-key-id");
            Preconditions.checkArgument(StringUtils.isNotBlank(properties.getAccessKeySecret())
                    && !"disabled".equals(properties.getAccessKeySecret()), "请配置 aliyun.mps.access-key-secret");
            Preconditions.checkArgument(!properties.getQualityList().isEmpty(), "请配置 aliyun.mps.templates 或 aliyun.mps.template-id");
        }

        Config config = new Config()
                .setAccessKeyId(properties.getAccessKeyId())
                .setAccessKeySecret(properties.getAccessKeySecret())
                .setEndpoint(properties.getEndpoint());

        return new AliyunIceClient(new Client(config));
    }

    @Bean("mpsOssClient")
    public OSS mpsOssClient(MpsProperties properties) {
        return new OSSClientBuilder().build(
                properties.getOssEndpoint(),
                properties.getAccessKeyId(),
                properties.getAccessKeySecret());
    }
}
