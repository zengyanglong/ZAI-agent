package com.zyl.zaiagent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zyl.zaiagent.entity.ChatMessageEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessageEntity> {
}
