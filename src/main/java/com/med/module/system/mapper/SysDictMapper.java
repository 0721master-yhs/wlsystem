package com.med.module.system.mapper;

import com.med.module.system.entity.SysDict;
import com.med.module.system.vo.DictItemVO;
import com.med.module.system.vo.DictTypeVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数据字典 Mapper。SQL 见 resources/mapper/SysDictMapper.xml（含动态条件，不放注解里）。
 */
@Mapper
public interface SysDictMapper {

    /** 全部类型 + 条目数统计，按 sort_no 排序 */
    List<DictTypeVO> selectTypes();

    /** 字典项查询；type/keyword 为 null 时不过滤，status 为 null 时含停用项 */
    List<DictItemVO> selectItems(@Param("type") String type,
                                 @Param("keyword") String keyword,
                                 @Param("status") Integer status);

    /** 全部启用项（下拉框数据源），按类型、排序号输出 */
    List<DictItemVO> selectEnabledItems();

    DictItemVO selectById(@Param("id") Long id);

    /** 类型是否存在 */
    int countType(@Param("type") String type);

    /** 同类型下取值是否已存在（excludeId 用于修改时排除自身） */
    int countCode(@Param("type") String type,
                  @Param("code") String code,
                  @Param("excludeId") Long excludeId);

    int insert(SysDict dict);

    /** 只允许改显示名称、排序、状态、备注 */
    int update(SysDict dict);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);
}
