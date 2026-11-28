package com.quanxiaoha.xiaohashu.oss.biz.config;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.profile.DefaultProfile;
import com.google.common.base.Preconditions;
import com.quanxiaoha.xiaohashu.oss.biz.mps.AliyunMpsClient;
import com.quanxiaoha.xiaohashu.oss.biz.mps.MpsClient;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @description: 阿里云 MPS / OSS 客户端装配
 **/
@Configuration
public class MpsClientConfig {

    @Bean("mpsAcsClient")
    public DefaultAcsClient mpsAcsClient(MpsProperties mpsProperties,
                                         @Value("${storage.type:minio}") String storageType) throws ClientException {
        if ("aliyun-mps".equals(storageType)) {
            Preconditions.checkArgument(StringUtils.isNotBlank(mpsProperties.getAccessKeyId())
                    && !"disabled".equals(mpsProperties.getAccessKeyId()), "请配置 aliyun.mps.access-key-id");
            Preconditions.checkArgument(StringUtils.isNotBlank(mpsProperties.getAccessKeySecret())
                    && !"disabled".equals(mpsProperties.getAccessKeySecret()), "请配置 aliyun.mps.access-key-secret");
            Preconditions.checkArgument(StringUtils.isNotBlank(mpsProperties.getPipelineId()), "请配置 aliyun.mps.pipeline-id");
            Preconditions.checkArgument(StringUtils.isNotBlank(mpsProperties.getTemplateId()), "请配置 aliyun.mps.template-id");
        }

        DefaultProfile profile = DefaultProfile.getProfile(
                mpsProperties.getRegionId(),
                mpsProperties.getAccessKeyId(),
                mpsProperties.getAccessKeySecret());
        return new DefaultAcsClient(profile);
    }

    @Bean("mpsOssClient")
    public OSS mpsOssClient(MpsProperties mpsProperties) {
        return new OSSClientBuilder().build(
                mpsProperties.getOssEndpoint(),
                mpsProperties.getAccessKeyId(),
                mpsProperties.getAccessKeySecret());
    }

    @Bean
    public MpsClient mpsClient(@Qualifier("mpsAcsClient") DefaultAcsClient mpsAcsClient) {
        return new AliyunMpsClient(mpsAcsClient);
    }
}
