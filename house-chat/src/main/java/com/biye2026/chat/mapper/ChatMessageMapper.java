package com.biye2026.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.biye2026.chat.domain.ChatMessage;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 聊天消息表 Mapper。
 */
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    /** 统计本人某会话未读数（对方发送且 id 大于已读水位） */
    @Select("SELECT COUNT(*) FROM chat_message WHERE conversation_id = #{conversationId} "
            + "AND sender_id != #{userId} AND id > #{lastReadMessageId}")
    Long countUnread(@Param("conversationId") Long conversationId,
                     @Param("userId") Long userId,
                     @Param("lastReadMessageId") Long lastReadMessageId);

    /** 查询会话内最新消息ID（用于已读水位推进） */
    @Select("SELECT COALESCE(MAX(id), 0) FROM chat_message WHERE conversation_id = #{conversationId}")
    Long getLatestMessageId(@Param("conversationId") Long conversationId);
}
