package com.quanxiaoha.xiaohashu.oss.biz.config;

import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.profile.DefaultProfile;
import org.springframework.context.annotation.Bean;

/**
 * @description: 阿里云 VOD SDK 客户端装配（已下线，不再作为 Spring Bean 加载）
 **/
public class VodClientConfig {

    @Bean
    public DefaultAcsClient vodAcsClient(VodProperties vodProperties) throws ClientException {
        DefaultProfile profile = DefaultProfile.getProfile(
                vodProperties.getRegionId(),
                vodProperties.getAccessKeyId(),
                vodProperties.getAccessKeySecret());
        return new DefaultAcsClient(profile);
    }
}
