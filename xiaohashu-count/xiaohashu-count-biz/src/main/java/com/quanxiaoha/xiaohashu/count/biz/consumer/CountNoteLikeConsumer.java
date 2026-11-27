package com.quanxiaoha.xiaohashu.count.biz.consumer;

import com.github.phantomthief.collection.BufferTrigger;
import com.quanxiaoha.framework.common.util.JsonUtils;
import com.quanxiaoha.xiaohashu.count.biz.constant.MQConstants;
import com.quanxiaoha.xiaohashu.count.biz.constant.RedisKeyConstants;
import com.quanxiaoha.xiaohashu.count.biz.domain.dataobject.NoteCountDO;
import com.quanxiaoha.xiaohashu.count.biz.domain.mapper.NoteCountDOMapper;
import com.quanxiaoha.xiaohashu.count.biz.enums.LikeUnlikeTypeEnum;
import com.quanxiaoha.xiaohashu.count.biz.service.impl.CountServiceImpl;
import com.quanxiaoha.xiaohashu.count.model.dto.LikeUnlikeMqDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @description: 计数：笔记点赞数
 **/
@Component
@RocketMQMessageListener(consumerGroup = "xiaohashu_group_" + MQConstants.TOPIC_LIKE_UNLIKE,
        topic = MQConstants.TOPIC_LIKE_UNLIKE)
@Slf4j
public class CountNoteLikeConsumer implements RocketMQListener<String> {

    /**
     * 点赞事件去重有效期
     */
    private static final Duration EVENT_DEDUP_TTL = Duration.ofMinutes(10);

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private RocketMQTemplate rocketMQTemplate;

    @Resource
    private NoteCountDOMapper noteCountDOMapper;

    private final BufferTrigger<String> bufferTrigger = BufferTrigger.<String>batchBlocking()
            .bufferSize(50000)
            .batchSize(1000)
            .linger(Duration.ofSeconds(1))
            .setConsumerEx(this::consumeMessages)
            .build();

    @Override
    public void onMessage(String body) {
        log.info("## 消费到了 MQ 【计数: 笔记点赞数】, {}...", body);

        if (StringUtils.isBlank(body)) {
            return;
        }

        LikeUnlikeMqDTO likeUnlikeMqDTO = JsonUtils.parseObject(body, LikeUnlikeMqDTO.class);

        if (Objects.isNull(likeUnlikeMqDTO)
                || Objects.isNull(likeUnlikeMqDTO.getNoteId())
                || StringUtils.isBlank(likeUnlikeMqDTO.getEventId())) {
            return;
        }

        // 幂等：同一个事件只处理一次
        Boolean first = redisTemplate.opsForValue()
                .setIfAbsent(RedisKeyConstants.buildLikeEventKey(likeUnlikeMqDTO.getEventId()), "1", EVENT_DEDUP_TTL);

        if (!Boolean.TRUE.equals(first)) {
            log.info("==> 重复的点赞事件，已忽略, eventId: {}", likeUnlikeMqDTO.getEventId());
            return;
        }

        bufferTrigger.enqueue(body);
    }

    private void consumeMessages(List<String> bodies) {
        log.info("==> 聚合点赞消息, size: {}", bodies.size());

        Map<Long, Integer> deltaMap = new HashMap<>();

        for (String body : bodies) {
            LikeUnlikeMqDTO dto = JsonUtils.parseObject(body, LikeUnlikeMqDTO.class);

            if (Objects.isNull(dto) || Objects.isNull(dto.getNoteId())) {
                continue;
            }

            LikeUnlikeTypeEnum typeEnum = LikeUnlikeTypeEnum.valueOf(dto.getType());

            if (Objects.isNull(typeEnum)) {
                continue;
            }

            int delta = Objects.equals(typeEnum, LikeUnlikeTypeEnum.LIKE) ? 1 : -1;
            deltaMap.merge(dto.getNoteId(), delta, Integer::sum);
        }

        if (deltaMap.isEmpty()) {
            return;
        }

        Map<Long, Long> absoluteCountMap = new HashMap<>();

        deltaMap.forEach((noteId, delta) -> {
            if (Objects.equals(delta, 0)) {
                return;
            }

            Long likeTotal = applyDeltaToRedis(noteId, delta);

            if (Objects.nonNull(likeTotal)) {
                absoluteCountMap.put(noteId, likeTotal);
            }
        });

        absoluteCountMap.forEach(this::sendToDb);
    }

    /**
     * 更新 Redis 中的点赞数，返回更新后的绝对值
     */
    private Long applyDeltaToRedis(Long noteId, int delta) {
        String redisKey = RedisKeyConstants.buildCountNoteKey(noteId);

        if (!Boolean.TRUE.equals(redisTemplate.hasKey(redisKey))) {
            NoteCountDO noteCountDO = noteCountDOMapper.selectByNoteId(noteId);
            long dbLikeTotal = Objects.isNull(noteCountDO) || Objects.isNull(noteCountDO.getLikeTotal())
                    ? 0L
                    : Math.max(noteCountDO.getLikeTotal(), 0L);

            redisTemplate.opsForHash().putIfAbsent(redisKey, RedisKeyConstants.FIELD_LIKE_TOTAL, dbLikeTotal);
            redisTemplate.opsForHash().putIfAbsent(redisKey, RedisKeyConstants.FIELD_COLLECT_TOTAL,
                    Objects.isNull(noteCountDO) ? 0L
                            : Objects.requireNonNullElse(noteCountDO.getCollectTotal(), 0L));
            redisTemplate.opsForHash().putIfAbsent(redisKey, RedisKeyConstants.FIELD_COMMENT_TOTAL,
                    Objects.isNull(noteCountDO) ? 0L
                            : Objects.requireNonNullElse(noteCountDO.getCommentTotal(), 0L));
            redisTemplate.expire(redisKey, CountServiceImpl.NOTE_COUNT_CACHE_TTL);
        }

        Long likeTotal = redisTemplate.opsForHash().increment(redisKey, RedisKeyConstants.FIELD_LIKE_TOTAL, delta);

        if (Objects.isNull(likeTotal)) {
            return null;
        }

        if (likeTotal < 0) {
            redisTemplate.opsForHash().put(redisKey, RedisKeyConstants.FIELD_LIKE_TOTAL, 0L);
            return 0L;
        }

        return likeTotal;
    }

    /**
     * 发送绝对计数，异步落库
     */
    private void sendToDb(Long noteId, Long likeTotal) {
        Map<Long, Long> payload = Map.of(noteId, likeTotal);
        Message<String> message = MessageBuilder.withPayload(JsonUtils.toJsonString(payload)).build();

        rocketMQTemplate.asyncSendOrderly(MQConstants.TOPIC_COUNT_NOTE_LIKE_2_DB, message,
                String.valueOf(noteId), new SendCallback() {
                    @Override
                    public void onSuccess(SendResult sendResult) {
                        log.info("==> 【计数服务：笔记点赞数入库】MQ 发送成功, sendResult: {}", sendResult);
                    }

                    @Override
                    public void onException(Throwable throwable) {
                        log.error("==> 【计数服务：笔记点赞数入库】MQ 发送异常: ", throwable);
                    }
                });
    }
}
