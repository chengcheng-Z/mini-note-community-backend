package com.quanxiaoha.xiaohashu.note.biz.domain.mapper;

import com.quanxiaoha.xiaohashu.note.biz.domain.dataobject.NoteCountDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface NoteCountDOMapper {

    NoteCountDO selectByNoteId(@Param("noteId") Long noteId);

    List<NoteCountDO> selectByNoteIds(@Param("noteIds") List<Long> noteIds);

    int upsertLikeTotal(@Param("noteId") Long noteId,
                        @Param("delta") int delta);
}
