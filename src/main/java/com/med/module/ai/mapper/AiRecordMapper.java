package com.med.module.ai.mapper;

import com.med.module.ai.entity.AiRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

/**
 * 智能能力留痕写入（ai_record）。
 */
@Mapper
public interface AiRecordMapper {

    @Insert("""
            INSERT INTO ai_record (capability, patient_id, input_digest, output, basis,
                                   duration_ms, status, degraded_reason, confirmed_by)
            VALUES (#{capability}, #{patientId}, #{inputDigest}, #{output}, #{basis},
                    #{durationMs}, #{status}, #{degradedReason}, #{confirmedBy})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AiRecord record);
}
