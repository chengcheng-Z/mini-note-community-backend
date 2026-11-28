package com.quanxiaoha.xiaohashu.note.biz.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.RandomUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.google.common.base.Preconditions;
import com.quanxiaoha.framework.biz.context.holder.LoginUserContextHolder;
import com.quanxiaoha.framework.common.exception.BizException;
import com.quanxiaoha.framework.common.response.PageResponse;
import com.quanxiaoha.framework.common.response.Response;
import com.quanxiaoha.framework.common.util.JsonUtils;
import com.quanxiaoha.xiaohashu.count.dto.rsp.FindNoteCountRspDTO;
import com.quanxiaoha.xiaohashu.count.model.dto.LikeUnlikeMqDTO;
import com.quanxiaoha.xiaohashu.note.biz.constant.MQConstants;
import com.quanxiaoha.xiaohashu.note.biz.constant.RedisKeyConstants;
import com.quanxiaoha.xiaohashu.note.biz.domain.dataobject.NoteDO;
import com.quanxiaoha.xiaohashu.note.biz.domain.dataobject.NoteLikeDO;
import com.quanxiaoha.xiaohashu.note.biz.domain.mapper.NoteDOMapper;
import com.quanxiaoha.xiaohashu.note.biz.domain.mapper.NoteLikeDOMapper;
import com.quanxiaoha.xiaohashu.note.biz.domain.mapper.TopicDOMapper;
import com.quanxiaoha.xiaohashu.note.biz.enums.NoteStatusEnum;
import com.quanxiaoha.xiaohashu.note.biz.enums.NoteTypeEnum;
import com.quanxiaoha.xiaohashu.note.biz.enums.NoteVisibleEnum;
import com.quanxiaoha.xiaohashu.note.biz.enums.ResponseCodeEnum;
import com.quanxiaoha.xiaohashu.note.biz.model.vo.*;
import com.quanxiaoha.xiaohashu.note.biz.rpc.CountRpcService;
import com.quanxiaoha.xiaohashu.note.biz.rpc.DistributedIdGeneratorRpcService;
import com.quanxiaoha.xiaohashu.note.biz.rpc.KeyValueRpcService;
import com.quanxiaoha.xiaohashu.note.biz.rpc.RelationRpcService;
import com.quanxiaoha.xiaohashu.note.biz.rpc.UserRpcService;
import com.quanxiaoha.xiaohashu.note.biz.rpc.VideoRpcService;
import com.quanxiaoha.xiaohashu.note.biz.service.NoteService;
import com.quanxiaoha.xiaohashu.oss.dto.VideoAssetDTO;
import com.quanxiaoha.xiaohashu.user.dto.resp.FindUserByIdRspDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class NoteServiceImpl implements NoteService {
    @Resource
    private RocketMQTemplate rocketMQTemplate;
     @Resource
     private NoteDOMapper noteDOMapper;
     @Resource
     private TopicDOMapper topicDOMapper;
     @Resource
     private DistributedIdGeneratorRpcService distributedIdGeneratorRpcService;
     @Resource
     private KeyValueRpcService keyValueRpcService;
    @Resource
    private UserRpcService userRpcService;

    @Resource
    private NoteLikeDOMapper noteLikeDOMapper;

    @Resource
    private CountRpcService countRpcService;

    @Resource
    private RelationRpcService relationRpcService;

    @Resource
    private VideoRpcService videoRpcService;

    @Resource(name = "taskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private RedisTemplate<String,String> redisTemplate;


    /**
     * 笔记详情本地缓存
     */
    private static final int LIKED_USERS_LIMIT = 100;

    private static final Cache<Long, String> LOCAL_CACHE = Caffeine.newBuilder()
            .initialCapacity(10000) // 设置初始容量为 10000 个条目
            .maximumSize(10000) // 设置缓存的最大容量为 10000 个条目
            .expireAfterWrite(1, TimeUnit.HOURS) // 设置缓存条目在写入后 1 小时过期
            .build();


    /**
     * 笔记发布
     * @param publishNoteReqVO
     * @return
     */
    @Override

    public Response<Long> publishNote(PublishNoteReqVO publishNoteReqVO) {
        //笔记类型
        Integer type =publishNoteReqVO.getType();

        //获得对应类型的枚举
        NoteTypeEnum noteTypeEnum = NoteTypeEnum.valueOf(type);
        // 若非图文、视频，抛出业务业务异常
        if(Objects.isNull(noteTypeEnum)) {
            throw new BizException(ResponseCodeEnum.NOTE_TYPE_ERROR);
        }
        Long creatorId = LoginUserContextHolder.getUserId();

        // 笔记内容是否为空，默认值为 true，即空
         String imgUris =null;
        Boolean isContentEmpty =true;
        String videoUri =null;
        String videoKey =null;
        switch (noteTypeEnum) {
            case IMAGE_TEXT :
                List<String> imgUriList =publishNoteReqVO.getImgUris();
                Preconditions.checkArgument(imgUriList.size()<=8, "笔记图片不能多于 8 张");
                imgUris = StringUtils.join(imgUriList,",");
                break;
            case VIDEO:
                videoKey = publishNoteReqVO.getVideoKey();
                validateVideoKey(videoKey, creatorId);
                break;
            default:
                break;

        }
        //调用RPC生成分布式id用于笔记id
        String snowflakeIdId = distributedIdGeneratorRpcService.getSnowflakeId();
        //笔记内容的UUID
        String contentUuid =null;
        //笔记内容
        String content = publishNoteReqVO.getContent();
        //如果用户写了内容
        if(StringUtils.isNotBlank(content)) {
            isContentEmpty = false;
            contentUuid = UUID.randomUUID().toString();
            //调用kv键值服务
            boolean isSavedSuccess = keyValueRpcService.saveNoteContent(contentUuid, content);
            if (!isSavedSuccess) {
                throw new BizException(ResponseCodeEnum.NOTE_PUBLISH_FAIL);
            }
        }
            //话题
            Long topicId = publishNoteReqVO.getTopicId();
            String topicName =null;
            if(Objects.nonNull(topicId)){
                topicName =topicDOMapper.selectNameByPrimaryKey(topicId);
            }
            //构建笔记DO对象
            NoteDO noteDO = NoteDO.builder()
                    .id(Long.valueOf(snowflakeIdId))
                    .isContentEmpty(isContentEmpty)
                    .creatorId(creatorId)
                    .imgUris(imgUris)
                    .title(publishNoteReqVO.getTitle())
                    .topicId(publishNoteReqVO.getTopicId())
                    .topicName(topicName)
                    .type(type)
                    .visible(NoteVisibleEnum.PUBLIC.getCode())
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .status(NoteStatusEnum.NORMAL.getCode())
                    .isTop(Boolean.FALSE)
                    .videoUri(videoUri)
                    .videoKey(videoKey)
                    .contentUuid(contentUuid)
                    .build();
           try{
               int inserted = noteDOMapper.insert(noteDO);

               if (inserted <= 0) {
                   throw new BizException(ResponseCodeEnum.NOTE_PUBLISH_FAIL);
               }
           }catch (Exception e){
               log.error("==> 笔记存储失败", e);

               // RPC: 笔记保存失败，则删除笔记内容
               if (StringUtils.isNotBlank(contentUuid)) {
                   keyValueRpcService.deleteNoteContent(contentUuid);
               }

               if (e instanceof BizException bizException) {
                   throw bizException;
               }

               throw new BizException(ResponseCodeEnum.NOTE_PUBLISH_FAIL);
        }
           return Response.success(noteDO.getId());
    }

    /**
     * 查询笔记详情
     * @param findNoteDetailReqVO
     * @return
     */
    @Override
    public Response<FindNoteDetailRspVO> findNoteDetail(FindNoteDetailReqVO findNoteDetailReqVO) throws ExecutionException, InterruptedException {
        Long noteId =findNoteDetailReqVO.getId();
        Long userId = LoginUserContextHolder.getUserId();
       //先查本地缓存
        String findNoteDetailRspVOStrLocalCache =LOCAL_CACHE.getIfPresent(noteId);
        if(StringUtils.isNotBlank(findNoteDetailRspVOStrLocalCache)){
            FindNoteDetailRspVO findNoteDetailRspVO = JsonUtils.parseObject(findNoteDetailRspVOStrLocalCache, FindNoteDetailRspVO.class);
            log.info("==> 命中了本地缓存；{}", findNoteDetailRspVOStrLocalCache);
            // 可见性校验
            checkNoteVisibleFromVO(userId, findNoteDetailRspVO);
            return Response.success(enrichNoteDetail(findNoteDetailRspVO, userId));
        }


        //从redis缓存中查找
        String noteDetailRedisKey = RedisKeyConstants.buildNoteDetailKey(noteId);
        String noteDetailJson =redisTemplate.opsForValue().get(noteDetailRedisKey);
        // 若缓存中有该笔记的数据，则直接返回
        if (StringUtils.isNotBlank(noteDetailJson)) {
            FindNoteDetailRspVO findNoteDetailRspVO = JsonUtils.parseObject(noteDetailJson, FindNoteDetailRspVO.class);
            // 异步线程中将用户信息存入本地缓存
            threadPoolTaskExecutor.submit(() -> {
                // 写入本地缓存
                LOCAL_CACHE.put(noteId,
                        Objects.isNull(findNoteDetailRspVO) ? "null" : JsonUtils.toJsonString(findNoteDetailRspVO));
            });
            // 可见性校验
            checkNoteVisibleFromVO(userId, findNoteDetailRspVO);

            return Response.success(enrichNoteDetail(findNoteDetailRspVO, userId));
        }


        //如果缓存中没有，则查数据库
        NoteDO noteDO =noteDOMapper.selectByPrimaryKey(noteId);
        if(Objects.isNull(noteDO)){
            threadPoolTaskExecutor.execute(() -> {
                // 防止缓存穿透，将空数据存入 Redis 缓存 (过期时间不宜设置过长)
                // 保底1分钟 + 随机秒数
                long expireSeconds = 60 + RandomUtil.randomInt(60);
                redisTemplate.opsForValue().set(noteDetailRedisKey, "null", expireSeconds, TimeUnit.SECONDS);
            });
            throw new BizException(ResponseCodeEnum.NOTE_NOT_FOUND);
        }
        Integer visible = noteDO.getVisible();
        checkNoteVisible(visible,userId,noteDO.getCreatorId());
        Long creatorId = noteDO.getCreatorId();
        // 并发查询优化
        // RPC: 调用用户服务
        CompletableFuture<FindUserByIdRspDTO> userResultFuture = CompletableFuture
                .supplyAsync(() -> userRpcService.findById(creatorId), threadPoolTaskExecutor);
        // RPC: 调用 K-V 存储服务获取内容
        CompletableFuture<String> contentResultFuture = CompletableFuture.completedFuture(null);
        if (Objects.equals(noteDO.getIsContentEmpty(), Boolean.FALSE)) {
            contentResultFuture = CompletableFuture
                    .supplyAsync(() -> keyValueRpcService.findNoteContent(noteDO.getContentUuid()), threadPoolTaskExecutor);
        }
        CompletableFuture<String> finalContentResultFuture = contentResultFuture;
        CompletableFuture<FindNoteDetailRspVO> resultFuture = CompletableFuture
                .allOf(userResultFuture, contentResultFuture)
                .thenApply(s -> {
                    // 获取 Future 返回的结果
                    FindUserByIdRspDTO findUserByIdRspDTO = userResultFuture.join();
                    String content = finalContentResultFuture.join();

                    // 笔记类型
                    Integer noteType = noteDO.getType();
                    // 图文笔记图片链接(字符串)
                    String imgUrisStr = noteDO.getImgUris();
                    // 图文笔记图片链接(集合)
                    List<String> imgUris = null;
                    // 如果查询的是图文笔记，需要将图片链接的逗号分隔开，转换成集合
                    if (Objects.equals(noteType, NoteTypeEnum.IMAGE_TEXT.getCode())
                            && StringUtils.isNotBlank(imgUrisStr)) {
                        imgUris = List.of(imgUrisStr.split(","));
                    }

                    VideoAssetDTO videoAsset = null;
                    if (Objects.equals(noteType, NoteTypeEnum.VIDEO.getCode())
                            && StringUtils.isNotBlank(noteDO.getVideoKey())) {
                        videoAsset = videoRpcService.find(noteDO.getVideoKey());
                    }

                    // 构建返参 VO 实体类
                    return FindNoteDetailRspVO.builder()
                            .id(noteDO.getId())
                            .type(noteDO.getType())
                            .title(noteDO.getTitle())
                            .content(content)
                            .imgUris(imgUris)
                            .topicId(noteDO.getTopicId())
                            .topicName(noteDO.getTopicName())
                            .creatorId(noteDO.getCreatorId())
                            .creatorName(findUserByIdRspDTO.getNickName())
                            .avatar(findUserByIdRspDTO.getAvatar())
                            .videoKey(noteDO.getVideoKey())
                            .videoStatus(videoAsset == null ? null : videoAsset.getStatus())
                            .videoCover(videoAsset == null ? null : videoAsset.getCoverUrl())
                            .videoDuration(videoAsset == null ? null : videoAsset.getDuration())
                            .updateTime(noteDO.getUpdateTime())
                            .visible(noteDO.getVisible())
                            .build();

                });

        // 获取拼装后的 FindNoteDetailRspVO
        FindNoteDetailRspVO findNoteDetailRspVO = resultFuture.get();

        // 视频未转码完成时不写缓存，避免把「处理中」状态缓存住
        boolean cacheable = !Objects.equals(findNoteDetailRspVO.getType(), NoteTypeEnum.VIDEO.getCode())
                || Objects.equals(findNoteDetailRspVO.getVideoStatus(), VideoAssetDTO.STATUS_READY);

        if (cacheable) {
            // 异步线程中将笔记详情存入 Redis
            threadPoolTaskExecutor.submit(() -> {
                String noteDetailJson1 = JsonUtils.toJsonString(findNoteDetailRspVO);
                // 过期时间（保底1天 + 随机秒数，将缓存过期时间打散，防止同一时间大量缓存失效，导致数据库压力太大）
                long expireSeconds = 60 * 60 * 24 + RandomUtil.randomInt(60 * 60 * 24);
                redisTemplate.opsForValue().set(noteDetailRedisKey, noteDetailJson1, expireSeconds, TimeUnit.SECONDS);
            });
        }

        return Response.success(enrichNoteDetail(findNoteDetailRspVO, userId));
    }
    /**
     * 笔记更新
     *
     * @param updateNoteReqVO
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response<?> updateNote(UpdateNoteReqVO updateNoteReqVO) {
        // 笔记 ID
        Long noteId = updateNoteReqVO.getId();
        // 笔记类型
        Integer type = updateNoteReqVO.getType();

        // 获取对应类型的枚举
        NoteTypeEnum noteTypeEnum = NoteTypeEnum.valueOf(type);

        // 若非图文、视频，抛出业务业务异常
        if (Objects.isNull(noteTypeEnum)) {
            throw new BizException(ResponseCodeEnum.NOTE_TYPE_ERROR);
        }

        Long currUserId = LoginUserContextHolder.getUserId();

        String imgUris = null;
        String videoUri = null;
        String videoKey = null;
        switch (noteTypeEnum) {
            case IMAGE_TEXT: // 图文笔记
                List<String> imgUriList = updateNoteReqVO.getImgUris();
                // 校验图片是否为空
                Preconditions.checkArgument(CollUtil.isNotEmpty(imgUriList), "笔记图片不能为空");
                // 校验图片数量
                Preconditions.checkArgument(imgUriList.size() <= 8, "笔记图片不能多于 8 张");

                imgUris = StringUtils.join(imgUriList, ",");
                break;
            case VIDEO: // 视频笔记
                videoKey = updateNoteReqVO.getVideoKey();
                validateVideoKey(videoKey, currUserId);
                break;
            default:
                break;
        }

        NoteDO selectNoteDO = noteDOMapper.selectByPrimaryKey(noteId);

        // 笔记不存在
        if (Objects.isNull(selectNoteDO)) {
            throw new BizException(ResponseCodeEnum.NOTE_NOT_FOUND);
        }

        // 判断权限：非笔记发布者不允许更新笔记
        if (!Objects.equals(currUserId, selectNoteDO.getCreatorId())) {
            throw new BizException(ResponseCodeEnum.NOTE_CANT_OPERATE);
        }



        // 话题
        Long topicId = updateNoteReqVO.getTopicId();
        String topicName = null;
        if (Objects.nonNull(topicId)) {
            topicName = topicDOMapper.selectNameByPrimaryKey(topicId);

            // 判断一下提交的话题, 是否是真实存在的
            if (StringUtils.isBlank(topicName)) throw new BizException(ResponseCodeEnum.TOPIC_NOT_FOUND);
        }

        // 删除 Redis 缓存
        String noteDetailRedisKey = RedisKeyConstants.buildNoteDetailKey(noteId);
        redisTemplate.delete(noteDetailRedisKey);

        // 更新笔记元数据表 t_note
        String content = updateNoteReqVO.getContent();
        NoteDO noteDO = NoteDO.builder()
                .id(noteId)
                .isContentEmpty(StringUtils.isBlank(content))
                .imgUris(imgUris)
                .title(updateNoteReqVO.getTitle())
                .topicId(updateNoteReqVO.getTopicId())
                .topicName(topicName)
                .type(type)
                .updateTime(LocalDateTime.now())
                .videoUri(videoUri)
                .videoKey(videoKey)
                .build();

        noteDOMapper.updateByPrimaryKey(noteDO);
        // 一致性保证：延迟双删策略
        // 异步发送延时消息
        Message<String> message = MessageBuilder.withPayload(String.valueOf(noteId))
                .build();

        rocketMQTemplate.asyncSend(MQConstants.TOPIC_DELAY_DELETE_NOTE_REDIS_CACHE, message,
                new SendCallback() {
                    @Override
                    public void onSuccess(SendResult sendResult) {
                        log.info("## 延时删除 Redis 笔记缓存消息发送成功...");
                    }

                    @Override
                    public void onException(Throwable e) {
                        log.error("## 延时删除 Redis 笔记缓存消息发送失败...", e);
                    }
                },
                3000, // 超时时间(毫秒)
                1 // 延迟级别，1 表示延时 1s
        );


        // 删除本地缓存
       // LOCAL_CACHE.invalidate(noteId);
        // 同步发送广播模式 MQ，将所有实例中的本地缓存都删除掉
        rocketMQTemplate.syncSend(MQConstants.TOPIC_DELETE_NOTE_LOCAL_CACHE, noteId);
        log.info("====> MQ：删除笔记本地缓存发送成功...");
        // 笔记内容更新
        // 查询此篇笔记内容对应的 UUID
        NoteDO noteDO1 = noteDOMapper.selectByPrimaryKey(noteId);
        String contentUuid = noteDO1.getContentUuid();

        // 笔记内容是否更新成功
        boolean isUpdateContentSuccess = false;
        if (StringUtils.isBlank(content)) {
            // 若笔记内容为空，则删除 K-V 存储
            isUpdateContentSuccess = keyValueRpcService.deleteNoteContent(contentUuid);
        } else {
            // 若将无内容的笔记，更新为了有内容的笔记，需要重新生成 UUID
            contentUuid = StringUtils.isBlank(contentUuid) ? UUID.randomUUID().toString() : contentUuid;
            // 调用 K-V 更新短文本
            isUpdateContentSuccess = keyValueRpcService.saveNoteContent(contentUuid, content);
        }

        // 如果更新失败，抛出业务异常，回滚事务
        if (!isUpdateContentSuccess) {
            throw new BizException(ResponseCodeEnum.NOTE_UPDATE_FAIL);
        }

        return Response.success();
    }

    @Override
    public void deleteNoteLocalCache(Long noteId) {
        LOCAL_CACHE.invalidate(noteId);
    }

    /**
     * 删除笔记
     *
     * @param deleteNoteReqVO
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response<?> deleteNote(DeleteNoteReqVO deleteNoteReqVO) {
        // 笔记 ID
        Long noteId = deleteNoteReqVO.getId();

        NoteDO selectNoteDO = noteDOMapper.selectByPrimaryKey(noteId);

        // 判断笔记是否存在
        if (Objects.isNull(selectNoteDO)) {
            throw new BizException(ResponseCodeEnum.NOTE_NOT_FOUND);
        }

        // 判断权限：非笔记发布者不允许删除笔记
        Long currUserId = LoginUserContextHolder.getUserId();
        if (!Objects.equals(currUserId, selectNoteDO.getCreatorId())) {
            throw new BizException(ResponseCodeEnum.NOTE_CANT_OPERATE);
        }


        // 逻辑删除
        NoteDO noteDO = NoteDO.builder()
                .id(noteId)
                .status(NoteStatusEnum.DELETED.getCode())
                .updateTime(LocalDateTime.now())
                .build();

         noteDOMapper.updateByPrimaryKeySelective(noteDO);


        // 删除缓存
        String noteDetailRedisKey = RedisKeyConstants.buildNoteDetailKey(noteId);
        redisTemplate.delete(noteDetailRedisKey);

        // 同步发送广播模式 MQ，将所有实例中的本地缓存都删除掉
        rocketMQTemplate.syncSend(MQConstants.TOPIC_DELETE_NOTE_LOCAL_CACHE, noteId);
        log.info("====> MQ：删除笔记本地缓存发送成功...");

        return Response.success();
    }

    /**
     * 笔记仅对自己可见
     *
     * @param updateNoteVisibleOnlyMeReqVO
     * @return
     */
    @Override
    public Response<?> visibleOnlyMe(UpdateNoteVisibleOnlyMeReqVO updateNoteVisibleOnlyMeReqVO) {
        // 笔记 ID
        Long noteId = updateNoteVisibleOnlyMeReqVO.getId();


        NoteDO selectNoteDO = noteDOMapper.selectByPrimaryKey(noteId);

        // 判断笔记是否存在
        if (Objects.isNull(selectNoteDO)) {
            throw new BizException(ResponseCodeEnum.NOTE_NOT_FOUND);
        }

        // 判断权限：非笔记发布者不允许修改笔记权限
        Long currUserId = LoginUserContextHolder.getUserId();
        if (!Objects.equals(currUserId, selectNoteDO.getCreatorId())) {
            throw new BizException(ResponseCodeEnum.NOTE_CANT_OPERATE);
        }


        // 构建更新 DO 实体类
        NoteDO noteDO = NoteDO.builder()
                .id(noteId)
                .visible(NoteVisibleEnum.PRIVATE.getCode()) // 可见性设置为仅对自己可见
                .updateTime(LocalDateTime.now())
                .build();

        // 执行更新 SQL
        int count = noteDOMapper.updateVisibleOnlyMe(noteDO);

        // 若影响的行数为 0，则表示该笔记无法修改为仅自己可见
        if (count == 0) {
            throw new BizException(ResponseCodeEnum.NOTE_CANT_VISIBLE_ONLY_ME);
        }

        // 删除 Redis 缓存
        String noteDetailRedisKey = RedisKeyConstants.buildNoteDetailKey(noteId);
        redisTemplate.delete(noteDetailRedisKey);

        // 同步发送广播模式 MQ，将所有实例中的本地缓存都删除掉
        rocketMQTemplate.syncSend(MQConstants.TOPIC_DELETE_NOTE_LOCAL_CACHE, noteId);
        log.info("====> MQ：删除笔记本地缓存发送成功...");

        return Response.success();
    }

    /**
     * 笔记置顶 / 取消置顶
     *
     * @param topNoteReqVO
     * @return
     */
    @Override
    public Response<?> topNote(TopNoteReqVO topNoteReqVO) {
        // 笔记 ID
        Long noteId = topNoteReqVO.getId();
        // 是否置顶
        Boolean isTop = topNoteReqVO.getIsTop();

        // 当前登录用户 ID
        Long currUserId = LoginUserContextHolder.getUserId();

        // 构建置顶/取消置顶 DO 实体类
        NoteDO noteDO = NoteDO.builder()
                .id(noteId)
                .isTop(isTop)
                .updateTime(LocalDateTime.now())
                .creatorId(currUserId) // 只有笔记所有者，才能置顶/取消置顶笔记
                .build();

        int count = noteDOMapper.updateIsTop(noteDO);

        if (count == 0) {
            throw new BizException(ResponseCodeEnum.NOTE_CANT_OPERATE);
        }

        // 删除 Redis 缓存
        String noteDetailRedisKey = RedisKeyConstants.buildNoteDetailKey(noteId);
        redisTemplate.delete(noteDetailRedisKey);

        // 同步发送广播模式 MQ，将所有实例中的本地缓存都删除掉
        rocketMQTemplate.syncSend(MQConstants.TOPIC_DELETE_NOTE_LOCAL_CACHE, noteId);
        log.info("====> MQ：删除笔记本地缓存发送成功...");

        return Response.success();
    }

    @Override
    public PageResponse<FindNoteFeedRspVO> findNoteFeed(FindNoteFeedReqVO findNoteFeedReqVO) {
        FindNoteFeedReqVO req = Objects.isNull(findNoteFeedReqVO)
                ? FindNoteFeedReqVO.builder().build()
                : findNoteFeedReqVO;
        int pageNo = Objects.isNull(req.getPageNo()) || req.getPageNo() < 1 ? 1 : req.getPageNo();
        int pageSize = Objects.isNull(req.getPageSize())
                ? 10 : Math.min(Math.max(req.getPageSize(), 1), 50);
        String tab = StringUtils.defaultIfBlank(req.getTab(), "recommend");
        Integer noteType = req.getNoteType();

        if (Objects.nonNull(noteType) && !Objects.equals(noteType, 0) && !Objects.equals(noteType, 1)) {
            noteType = null;
        }

        Long userId = LoginUserContextHolder.getUserId();
        Long creatorId = null;
        List<Long> creatorIds = null;
        boolean includePrivate = false;

        if (Objects.equals(tab, "mine")) {
            if (Objects.isNull(userId)) {
                return emptyFeed(pageNo, pageSize);
            }
            creatorId = userId;
            includePrivate = true;
        } else if (Objects.equals(tab, "follow")) {
            if (Objects.isNull(userId)) {
                return emptyFeed(pageNo, pageSize);
            }
            creatorIds = relationRpcService.findFollowingUserIds();

            if (CollUtil.isEmpty(creatorIds)) {
                return emptyFeed(pageNo, pageSize);
            }
        }

        long total = noteDOMapper.countFeed(creatorId, creatorIds, noteType, includePrivate);

        if (total <= 0) {
            return emptyFeed(pageNo, pageSize);
        }

        long offset = PageResponse.getOffset(pageNo, pageSize);
        List<NoteDO> notes = noteDOMapper.selectFeed(creatorId, creatorIds, noteType, includePrivate, offset, pageSize);

        if (CollUtil.isEmpty(notes)) {
            return PageResponse.success(Collections.emptyList(), pageNo, total, pageSize);
        }

        List<Long> noteIds = notes.stream().map(NoteDO::getId).toList();
        List<Long> creatorUserIds = notes.stream().map(NoteDO::getCreatorId).distinct().toList();
        Map<Long, FindUserByIdRspDTO> userMap = userRpcService.findByIds(creatorUserIds);

        Map<Long, FindNoteCountRspDTO> noteCountMap = countRpcService.findNoteCounts(noteIds);

        Set<Long> likedNoteIds = Objects.isNull(userId)
                ? Collections.emptySet()
                : new HashSet<>(noteLikeDOMapper.selectLikedNoteIds(userId, noteIds));

        List<String> videoKeys = notes.stream()
                .filter(note -> Objects.equals(note.getType(), NoteTypeEnum.VIDEO.getCode()))
                .map(NoteDO::getVideoKey)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        Map<String, VideoAssetDTO> videoAssetMap = videoRpcService.findByIds(videoKeys);

        List<FindNoteFeedRspVO> items = notes.stream()
                .map(note -> {
                    FindUserByIdRspDTO creator = userMap.get(note.getCreatorId());
                    String creatorName = Objects.isNull(creator)
                            ? "用户" + note.getCreatorId()
                            : creator.getNickName();
                    String avatar = Objects.isNull(creator) ? "" : creator.getAvatar();

                    return FindNoteFeedRspVO.builder()
                            .id(note.getId())
                            .type(note.getType())
                            .title(note.getTitle())
                            .cover(resolveCover(note, videoAssetMap))
                            .videoKey(note.getVideoKey())
                            .videoStatus(resolveVideoStatus(note, videoAssetMap))
                            .videoDuration(resolveVideoDuration(note, videoAssetMap))
                            .creator(FindNoteFeedRspVO.Creator.builder()
                                    .id(note.getCreatorId())
                                    .nickName(creatorName)
                                    .avatar(avatar)
                                    .build())
                            .likeCount(Objects.requireNonNullElse(
                                    Objects.isNull(noteCountMap.get(note.getId()))
                                            ? null : noteCountMap.get(note.getId()).getLikeTotal(),
                                    0L))
                            .liked(likedNoteIds.contains(note.getId()))
                            .createTime(note.getCreateTime())
                            .build();
                })
                .toList();

        return PageResponse.success(items, pageNo, total, pageSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response<?> likeNote(LikeNoteReqVO likeNoteReqVO) {
        Long noteId = likeNoteReqVO.getNoteId();
        Long userId = LoginUserContextHolder.getUserId();
        Preconditions.checkArgument(Objects.nonNull(userId), "请先登录");

        boolean changed = changeNoteLike(noteId, true, userId);

        if (changed) {
            sendLikeMqAfterCommit(userId, noteId, 1);
            updateLikedUsersZSetAfterCommit(userId, noteId, true);
        }

        return Response.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response<?> unlikeNote(LikeNoteReqVO likeNoteReqVO) {
        Long noteId = likeNoteReqVO.getNoteId();
        Long userId = LoginUserContextHolder.getUserId();
        Preconditions.checkArgument(Objects.nonNull(userId), "请先登录");

        boolean changed = changeNoteLike(noteId, false, userId);

        if (changed) {
            sendLikeMqAfterCommit(userId, noteId, 0);
            updateLikedUsersZSetAfterCommit(userId, noteId, false);
        }

        return Response.success();
    }

    @Override
    public Map<String, Boolean> findLikedStatus(LikedStatusReqVO likedStatusReqVO) {
        Map<String, Boolean> result = new LinkedHashMap<>();
        List<Long> noteIds = likedStatusReqVO.getNoteIds();

        if (CollUtil.isEmpty(noteIds)) {
            return result;
        }

        Long userId = LoginUserContextHolder.getUserId();

        Set<Long> likedNoteIds = Objects.isNull(userId)
                ? Collections.emptySet()
                : new HashSet<>(noteLikeDOMapper.selectLikedNoteIds(userId, noteIds));

        noteIds.forEach(noteId -> result.put(String.valueOf(noteId), likedNoteIds.contains(noteId)));
        return result;
    }

    @Override
    public List<LikedUserRspVO> findLikedUsers(Long noteId) {
        Preconditions.checkArgument(Objects.nonNull(noteId), "笔记 ID 不能为空");

        String key = RedisKeyConstants.buildNoteLikedUsersKey(noteId);
        Map<Long, Long> likedAtMap = new LinkedHashMap<>();

        Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet()
                .reverseRangeWithScores(key, 0, LIKED_USERS_LIMIT - 1);

        if (CollUtil.isEmpty(tuples)) {
            // Redis 未命中时从数据库回填
            List<NoteLikeDO> notesLiked = noteLikeDOMapper.selectLikedUsersByNoteId(noteId, LIKED_USERS_LIMIT);

            for (NoteLikeDO noteLikeDO : notesLiked) {
                if (Objects.isNull(noteLikeDO.getUserId())) {
                    continue;
                }

                long score = Objects.isNull(noteLikeDO.getCreateTime())
                        ? System.currentTimeMillis()
                        : noteLikeDO.getCreateTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

                likedAtMap.put(noteLikeDO.getUserId(), score);
                redisTemplate.opsForZSet().add(key, String.valueOf(noteLikeDO.getUserId()), score);
            }

            trimLikedUsersZSet(key);
        } else {
            for (ZSetOperations.TypedTuple<String> tuple : tuples) {
                if (Objects.isNull(tuple.getValue()) || Objects.isNull(tuple.getScore())) {
                    continue;
                }

                try {
                    likedAtMap.put(Long.valueOf(tuple.getValue()), tuple.getScore().longValue());
                } catch (NumberFormatException e) {
                    log.warn("==> 点赞用户缓存数据异常, value: {}", tuple.getValue());
                }
            }
        }

        if (likedAtMap.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, FindUserByIdRspDTO> userMap = userRpcService.findByIds(likedAtMap.keySet());
        List<LikedUserRspVO> result = new ArrayList<>(likedAtMap.size());

        likedAtMap.forEach((userId, likedAt) -> {
            FindUserByIdRspDTO user = userMap.get(userId);
            result.add(LikedUserRspVO.builder()
                    .userId(userId)
                    .nickname(Objects.isNull(user) ? "用户" + userId : user.getNickName())
                    .avatar(Objects.isNull(user) ? null : user.getAvatar())
                    .likedAt(likedAt)
                    .build());
        });

        return result;
    }

    /**
     * 事务提交后更新点赞用户 ZSet
     */
    private void updateLikedUsersZSetAfterCommit(Long userId, Long noteId, boolean liked) {
        String key = RedisKeyConstants.buildNoteLikedUsersKey(noteId);

        Runnable task = () -> {
            try {
                if (liked) {
                    redisTemplate.opsForZSet().add(key, String.valueOf(userId), System.currentTimeMillis());
                    trimLikedUsersZSet(key);
                } else {
                    redisTemplate.opsForZSet().remove(key, String.valueOf(userId));
                }
            } catch (Exception e) {
                log.error("==> 更新点赞用户 ZSet 失败, noteId: {}, userId: {}", noteId, userId, e);
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    private void trimLikedUsersZSet(String key) {
        Long size = redisTemplate.opsForZSet().zCard(key);

        if (Objects.nonNull(size) && size > LIKED_USERS_LIMIT) {
            redisTemplate.opsForZSet().removeRange(key, 0, size - LIKED_USERS_LIMIT - 1);
        }
    }

    private PageResponse<FindNoteFeedRspVO> emptyFeed(int pageNo, int pageSize) {
        return PageResponse.success(Collections.emptyList(), pageNo, 0, pageSize);
    }

    private String firstImage(NoteDO note) {
        if (!Objects.equals(note.getType(), NoteTypeEnum.IMAGE_TEXT.getCode())
                || StringUtils.isBlank(note.getImgUris())) {
            return "";
        }

        return note.getImgUris().split(",")[0];
    }

    private String resolveCover(NoteDO note, Map<String, VideoAssetDTO> videoAssetMap) {
        if (!Objects.equals(note.getType(), NoteTypeEnum.VIDEO.getCode())) {
            return firstImage(note);
        }
        VideoAssetDTO asset = videoAssetMap.get(note.getVideoKey());
        return asset == null || StringUtils.isBlank(asset.getCoverUrl()) ? "" : asset.getCoverUrl();
    }

    private Integer resolveVideoStatus(NoteDO note, Map<String, VideoAssetDTO> videoAssetMap) {
        VideoAssetDTO asset = videoAssetMap.get(note.getVideoKey());
        return asset == null ? null : asset.getStatus();
    }

    private Integer resolveVideoDuration(NoteDO note, Map<String, VideoAssetDTO> videoAssetMap) {
        VideoAssetDTO asset = videoAssetMap.get(note.getVideoKey());
        if (asset == null || asset.getDuration() == null) {
            return null;
        }
        return asset.getDuration().intValue();
    }

    /**
     * 变更点赞状态，只有状态真正发生变化才返回 true
     */
    private boolean changeNoteLike(Long noteId, boolean liked, Long userId) {
        NoteDO noteDO = noteDOMapper.selectByPrimaryKey(noteId);

        if (Objects.isNull(noteDO)) {
            throw new BizException(ResponseCodeEnum.NOTE_NOT_FOUND);
        }

        NoteLikeDO noteLikeDO = noteLikeDOMapper.selectByUserIdAndNoteId(userId, noteId);

        if (liked) {
            if (Objects.isNull(noteLikeDO)) {
                try {
                    noteLikeDOMapper.insertSelective(NoteLikeDO.builder()
                            .userId(userId)
                            .noteId(noteId)
                            .createTime(LocalDateTime.now())
                            .status(1)
                            .build());
                    return true;
                } catch (DuplicateKeyException e) {
                    log.info("==> 并发点赞，记录已存在, userId: {}, noteId: {}", userId, noteId);
                    return false;
                }
            }

            if (Objects.equals(noteLikeDO.getStatus(), 1)) {
                return false;
            }

            return noteLikeDOMapper.updateStatus(noteLikeDO.getId(), 1, 0) == 1;
        }

        if (Objects.isNull(noteLikeDO) || Objects.equals(noteLikeDO.getStatus(), 0)) {
            return false;
        }

        return noteLikeDOMapper.updateStatus(noteLikeDO.getId(), 0, 1) == 1;
    }

    /**
     * 事务提交后再发 MQ，避免点赞回滚但计数已增加
     */
    private void sendLikeMqAfterCommit(Long userId, Long noteId, int type) {
        LikeUnlikeMqDTO messageDTO = LikeUnlikeMqDTO.builder()
                .eventId(UUID.randomUUID().toString())
                .userId(userId)
                .noteId(noteId)
                .type(type)
                .createTime(LocalDateTime.now())
                .build();

        String payload = JsonUtils.toJsonString(messageDTO);
        Message<String> message = MessageBuilder.withPayload(payload).build();
        String hashKey = String.valueOf(noteId);

        Runnable sendTask = () -> rocketMQTemplate.asyncSendOrderly(MQConstants.TOPIC_LIKE_UNLIKE, message,
                hashKey, new SendCallback() {
                    @Override
                    public void onSuccess(SendResult sendResult) {
                        log.info("==> 笔记点赞计数 MQ 发送成功, sendResult: {}", sendResult);
                    }

                    @Override
                    public void onException(Throwable throwable) {
                        log.error("==> 笔记点赞计数 MQ 发送异常: ", throwable);
                    }
                });

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendTask.run();
                }
            });
        } else {
            sendTask.run();
        }
    }

    private void validateVideoKey(String videoKey, Long userId) {
        Preconditions.checkArgument(Objects.nonNull(userId), "请先登录");
        Preconditions.checkArgument(StringUtils.isNotBlank(videoKey), "请先上传视频");

        VideoAssetDTO asset = videoRpcService.find(videoKey);
        Preconditions.checkArgument(Objects.nonNull(asset), "视频不存在");
        Preconditions.checkArgument(Objects.equals(asset.getUserId(), userId), "视频不属于当前用户");
        Preconditions.checkArgument(
                Objects.nonNull(asset.getStatus())
                        && asset.getStatus() > VideoAssetDTO.STATUS_INIT
                        && asset.getStatus() < VideoAssetDTO.STATUS_FAILED,
                "视频尚未处理完成");
    }

    private FindNoteDetailRspVO enrichNoteDetail(FindNoteDetailRspVO findNoteDetailRspVO, Long userId) {
        if (Objects.isNull(findNoteDetailRspVO)) {
            return null;
        }

        FindNoteCountRspDTO noteCountDTO = countRpcService
                .findNoteCounts(Collections.singletonList(findNoteDetailRspVO.getId()))
                .get(findNoteDetailRspVO.getId());

        findNoteDetailRspVO.setLikeCount(Objects.isNull(noteCountDTO)
                ? 0L
                : Objects.requireNonNullElse(noteCountDTO.getLikeTotal(), 0L));

        boolean liked = false;

        if (Objects.nonNull(userId)) {
            NoteLikeDO noteLikeDO = noteLikeDOMapper.selectByUserIdAndNoteId(userId, findNoteDetailRspVO.getId());
            liked = Objects.nonNull(noteLikeDO) && Objects.equals(noteLikeDO.getStatus(), 1);
        }

        findNoteDetailRspVO.setLiked(liked);
        return findNoteDetailRspVO;
    }

    private void evictNoteDetailCache(Long noteId) {
        redisTemplate.delete(RedisKeyConstants.buildNoteDetailKey(noteId));
        LOCAL_CACHE.invalidate(noteId);
    }

    public void checkNoteVisible(Integer visible,Long currUserId,Long creatorId){
        if (Objects.equals(visible, NoteVisibleEnum.PRIVATE.getCode())
                && !Objects.equals(currUserId, creatorId)) { // 仅自己可见, 并且访问用户为笔记创建者才能访问，非本人则抛出异常
            throw new BizException(ResponseCodeEnum.NOTE_PRIVATE);
        }
    }
    /**
     * 校验笔记的可见性（针对 VO 实体类）
     * @param userId
     * @param findNoteDetailRspVO
     */
    private void checkNoteVisibleFromVO(Long userId, FindNoteDetailRspVO findNoteDetailRspVO) {
        if (Objects.nonNull(findNoteDetailRspVO)) {
            Integer visible = findNoteDetailRspVO.getVisible();
            checkNoteVisible(visible, userId, findNoteDetailRspVO.getCreatorId());
        }
        }


}
