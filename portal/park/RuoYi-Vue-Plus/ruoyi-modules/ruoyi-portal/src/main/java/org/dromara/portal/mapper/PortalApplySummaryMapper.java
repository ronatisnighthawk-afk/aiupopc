package org.dromara.portal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.portal.domain.PortalApplySummary;

/**
 * 门户入驻申请与学生认证的摘要 数据层
 */
public interface PortalApplySummaryMapper extends BaseMapper<PortalApplySummary> {

    /**
     * 按幂等键查一条：来源 + 申请类型 + 门户里的申请ID（uk_apply_summary）。没有时返回 null
     */
    @Select("select * from portal_apply_summary where source = #{source} and apply_kind = #{applyKind}"
        + " and ext_apply_id = #{extApplyId} limit 1")
    PortalApplySummary selectByBizKey(@Param("source") String source, @Param("applyKind") String applyKind,
                                      @Param("extApplyId") Long extApplyId);

}
