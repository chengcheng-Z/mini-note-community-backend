package com.quanxiaoha.xiaohashu.note.biz.constant;

/**
 * @author: 犬小哈
 * @date: 2024/5/21 15:04
 * @version: v1.0.0
 * @description: TODO
 **/
public class RedisKeyConstants {

    /**
     * 笔记详情 KEY 前缀
     */
    public static final String NOTE_DETAIL_KEY = "note:detail:";

    /**
     * 笔记点赞用户 ZSet KEY 前缀
     */
    public static final String NOTE_LIKED_USERS_KEY = "note:liked:users:";


    /**
     * 构建完整的笔记详情 KEY
     * @param noteId
     * @return
     */
    public static String buildNoteDetailKey(Long noteId) {
        return NOTE_DETAIL_KEY + noteId;
    }

    /**
     * 构建笔记点赞用户 ZSet KEY
     */
    public static String buildNoteLikedUsersKey(Long noteId) {
        return NOTE_LIKED_USERS_KEY + noteId;
    }

}

