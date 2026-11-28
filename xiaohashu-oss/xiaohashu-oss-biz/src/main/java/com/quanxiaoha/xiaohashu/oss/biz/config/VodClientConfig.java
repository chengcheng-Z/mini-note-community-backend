package com.quanxiaoha.xiaohashu.oss.biz.config;

import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.profile.DefaultProfile;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @description: 阿里云 VOD SDK 客户端装配
 **/
@Configuration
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
