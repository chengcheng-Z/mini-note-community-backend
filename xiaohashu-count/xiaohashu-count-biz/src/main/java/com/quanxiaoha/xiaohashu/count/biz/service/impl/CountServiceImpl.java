package com.quanxiaoha.xiaohashu.count.biz.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.quanxiaoha.xiaohashu.count.biz.constant.RedisKeyConstants;
import com.quanxiaoha.xiaohashu.count.biz.domain.dataobject.NoteCountDO;
import com.quanxiaoha.xiaohashu.count.biz.domain.mapper.NoteCountDOMapper;
import com.quanxiaoha.xiaohashu.count.biz.service.CountService;
import com.quanxiaoha.xiaohashu.count.dto.rsp.FindNoteCountRspDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @description: 计数服务
 **/
@Service
@Slf4j
public class CountServiceImpl implements CountService {

    /**
     * 笔记计数缓存过期时间
     */
    public static final Duration NOTE_COUNT_CACHE_TTL = Duration.ofHours(24);

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private NoteCountDOMapper noteCountDOMapper;

    @Override
    public List<FindNoteCountRspDTO> findNoteCounts(List<Long> noteIds) {
        if (CollUtil.isEmpty(noteIds)) {
            return Collections.emptyList();
        }

        List<Long> distinctNoteIds = new ArrayList<>(new LinkedHashSet<>(
                noteIds.stream().filter(Objects::nonNull).toList()
        ));

        if (distinctNoteIds.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, FindNoteCountRspDTO> resultMap = new HashMap<>();
        List<Long> missingNoteIds = new ArrayList<>();

        for (Long noteId : distinctNoteIds) {
            FindNoteCountRspDTO cached = readNoteCountFromRedis(noteId);

            if (Objects.nonNull(cached)) {
                resultMap.put(noteId, cached);
            } else {
                missingNoteIds.add(noteId);
            }
        }

        if (CollUtil.isNotEmpty(missingNoteIds)) {
            List<NoteCountDO> noteCounts = noteCountDOMapper.selectByNoteIds(missingNoteIds);
            Map<Long, NoteCountDO> noteCountMap = noteCounts.stream()
                    .collect(Collectors.toMap(NoteCountDO::getNoteId, Function.identity(), (a, b) -> a));

            for (Long noteId : missingNoteIds) {
                FindNoteCountRspDTO dto = toRspDTO(noteId, noteCountMap.get(noteId));
                writeNoteCountToRedis(dto);
                resultMap.put(noteId, dto);
            }
        }

        return distinctNoteIds.stream()
                .map(resultMap::get)
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * 从 Redis 读取笔记计数
     */
    private FindNoteCountRspDTO readNoteCountFromRedis(Long noteId) {
        String redisKey = RedisKeyConstants.buildCountNoteKey(noteId);
        Object likeTotal = redisTemplate.opsForHash().get(redisKey, RedisKeyConstants.FIELD_LIKE_TOTAL);

        if (Objects.isNull(likeTotal)) {
            return null;
        }

        Object collectTotal = redisTemplate.opsForHash().get(redisKey, RedisKeyConstants.FIELD_COLLECT_TOTAL);
        Object commentTotal = redisTemplate.opsForHash().get(redisKey, RedisKeyConstants.FIELD_COMMENT_TOTAL);

        return FindNoteCountRspDTO.builder()
                .noteId(noteId)
                .likeTotal(toLong(likeTotal))
                .collectTotal(toLong(collectTotal))
                .commentTotal(toLong(commentTotal))
                .build();
    }

    /**
     * 回填笔记计数到 Redis
     */
    private void writeNoteCountToRedis(FindNoteCountRspDTO dto) {
        String redisKey = RedisKeyConstants.buildCountNoteKey(dto.getNoteId());

        redisTemplate.opsForHash().putIfAbsent(redisKey, RedisKeyConstants.FIELD_LIKE_TOTAL,
                Objects.requireNonNullElse(dto.getLikeTotal(), 0L));
        redisTemplate.opsForHash().putIfAbsent(redisKey, RedisKeyConstants.FIELD_COLLECT_TOTAL,
                Objects.requireNonNullElse(dto.getCollectTotal(), 0L));
        redisTemplate.opsForHash().putIfAbsent(redisKey, RedisKeyConstants.FIELD_COMMENT_TOTAL,
                Objects.requireNonNullElse(dto.getCommentTotal(), 0L));
        redisTemplate.expire(redisKey, NOTE_COUNT_CACHE_TTL);
    }

    private FindNoteCountRspDTO toRspDTO(Long noteId, NoteCountDO noteCountDO) {
        return FindNoteCountRspDTO.builder()
                .noteId(noteId)
                .likeTotal(Objects.isNull(noteCountDO) ? 0L
                        : Objects.requireNonNullElse(noteCountDO.getLikeTotal(), 0L))
                .collectTotal(Objects.isNull(noteCountDO) ? 0L
                        : Objects.requireNonNullElse(noteCountDO.getCollectTotal(), 0L))
                .commentTotal(Objects.isNull(noteCountDO) ? 0L
                        : Objects.requireNonNullElse(noteCountDO.getCommentTotal(), 0L))
                .build();
    }

    private Long toLong(Object value) {
        if (Objects.isNull(value)) {
            return 0L;
        }

        if (value instanceof Number number) {
            return Math.max(number.longValue(), 0L);
        }

        try {
            return Math.max(Long.parseLong(String.valueOf(value)), 0L);
        } catch (NumberFormatException e) {
            log.warn("==> 笔记计数解析失败, value: {}", value);
            return 0L;
        }
    }
}
