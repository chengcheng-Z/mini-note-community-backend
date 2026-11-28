package com.quanxiaoha.xiaohashu.note.biz.domain.mapper;

import com.quanxiaoha.xiaohashu.note.biz.domain.dataobject.NoteLikeDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface NoteLikeDOMapper {
    int deleteByPrimaryKey(Long id);

    int insert(NoteLikeDO record);

    int insertSelective(NoteLikeDO record);

    NoteLikeDO selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(NoteLikeDO record);

    int updateByPrimaryKey(NoteLikeDO record);

    NoteLikeDO selectByUserIdAndNoteId(@Param("userId") Long userId,
                                       @Param("noteId") Long noteId);

    List<Long> selectLikedNoteIds(@Param("userId") Long userId,
                                  @Param("noteIds") List<Long> noteIds);

    int updateStatus(@Param("id") Long id,
                     @Param("status") Integer status,
                     @Param("expectedStatus") Integer expectedStatus);

    List<NoteLikeDO> selectLikedUsersByNoteId(@Param("noteId") Long noteId,
                                              @Param("limit") Integer limit);
}