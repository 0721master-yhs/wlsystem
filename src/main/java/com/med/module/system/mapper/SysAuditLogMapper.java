package com.med.module.system.mapper;

import com.med.module.system.dto.AccessLogQuery;
import com.med.module.system.dto.AuditQuery;
import com.med.module.system.entity.SysAuditLog;
import com.med.module.system.vo.AuditAccessLogVO;
import com.med.module.system.vo.AuditLogVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 审计日志与调阅日志的读写（F1-06）。
 *
 * <p>时间条件由服务层算好再传：{@code from} 含当天，{@code toExclusive} 是结束日期次日零点，
 * 这样用 {@code created_at < toExclusive} 就不会因为时分秒丢掉结束日当天的记录。</p>
 */
@Mapper
public interface SysAuditLogMapper {

    int insert(SysAuditLog log);

    long countLogs(@Param("q") AuditQuery q,
                   @Param("from") LocalDateTime from,
                   @Param("toExclusive") LocalDateTime toExclusive);

    List<AuditLogVO> selectLogs(@Param("q") AuditQuery q,
                                @Param("from") LocalDateTime from,
                                @Param("toExclusive") LocalDateTime toExclusive,
                                @Param("offset") int offset,
                                @Param("size") int size);

    long countAccessLogs(@Param("q") AccessLogQuery q,
                         @Param("from") LocalDateTime from,
                         @Param("toExclusive") LocalDateTime toExclusive);

    List<AuditAccessLogVO> selectAccessLogs(@Param("q") AccessLogQuery q,
                                            @Param("from") LocalDateTime from,
                                            @Param("toExclusive") LocalDateTime toExclusive,
                                            @Param("offset") int offset,
                                            @Param("size") int size);
}
