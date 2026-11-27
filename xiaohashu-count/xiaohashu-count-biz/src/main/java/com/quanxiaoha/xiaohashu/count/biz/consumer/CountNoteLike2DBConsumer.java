package com.quanxiaoha.xiaohashu.count.biz.consumer;

import cn.hutool.core.collection.CollUtil;
import com.google.common.util.concurrent.RateLimiter;
import com.quanxiaoha.framework.common.util.JsonUtils;
import com.quanxiaoha.xiaohashu.count.biz.constant.MQConstants;
import com.quanxiaoha.xiaohashu.count.biz.domain.mapper.NoteCountDOMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * @description: 计数：笔记点赞数入库
 **/
@Component
@RocketMQMessageListener(consumerGroup = "xiaohashu_group_" + MQConstants.TOPIC_COUNT_NOTE_LIKE_2_DB,
        topic = MQConstants.TOPIC_COUNT_NOTE_LIKE_2_DB)
@Slf4j
public class CountNoteLike2DBConsumer implements RocketMQListener<String> {

    @Resource
    private NoteCountDOMapper noteCountDOMapper;

    private final RateLimiter rateLimiter = RateLimiter.create(5000);

    @Override
    public void onMessage(String body) {
        rateLimiter.acquire();

        log.info("## 消费到了 MQ 【计数: 笔记点赞数入库】, {}...", body);

        if (StringUtils.isBlank(body)) {
            return;
        }

        Map<Long, Long> countMap = null;

        try {
            countMap = JsonUtils.parseMap(body, Long.class, Long.class);
        } catch (Exception e) {
            log.error("==> 解析笔记点赞数入库消息失败, body: {}", body, e);
        }

        if (CollUtil.isNotEmpty(countMap)) {
            countMap.forEach((noteId, likeTotal) -> {
                if (noteId != null && likeTotal != null) {
                    noteCountDOMapper.upsertLikeTotalByNoteId(noteId, Math.max(likeTotal, 0L));
                }
            });
        }
    }
}
