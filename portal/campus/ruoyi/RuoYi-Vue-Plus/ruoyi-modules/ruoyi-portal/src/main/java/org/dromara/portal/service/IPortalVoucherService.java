package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalVoucherBatchBo;
import org.dromara.portal.domain.bo.PortalVoucherBo;
import org.dromara.portal.domain.bo.PortalVoucherRuleBo;
import org.dromara.portal.domain.vo.PortalVoucherBatchVo;
import org.dromara.portal.domain.vo.PortalVoucherReportVo;
import org.dromara.portal.domain.vo.PortalVoucherRuleVo;
import org.dromara.portal.domain.vo.PortalVoucherVo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 券补（公共 AI 平台运营后台）：券种与发放规则、自动发放、批量发放、券记录、券补报表
 */
public interface IPortalVoucherService {

    PageResult<PortalVoucherRuleVo> queryRules(PageQuery pageQuery);

    /**
     * 全部券种（批量发放选择用）
     */
    List<PortalVoucherRuleVo> listRules();

    PortalVoucherRuleVo queryRule(Long ruleId);

    Boolean insertRule(PortalVoucherRuleBo bo);

    Boolean updateRule(PortalVoucherRuleBo bo);

    /**
     * 开启（0）或关闭（1）自动发放；开启时记下时间，只给这之后审核通过的发
     */
    Boolean changeRuleStatus(Long ruleId, String status);

    /**
     * 删除券种：已经发过券的不能删（可以关闭自动发放）
     */
    Boolean deleteRules(Collection<Long> ruleIds);

    PageResult<PortalVoucherVo> queryVouchers(PortalVoucherBo bo, PageQuery pageQuery);

    List<PortalVoucherVo> exportVouchers(PortalVoucherBo bo);

    /**
     * 手动作废一张可用的券
     */
    PortalVoucherVo voidVoucher(Long voucherId, String reason);

    /**
     * 立即执行一次记账与到期作废（平时每小时自动执行）
     */
    Map<String, Integer> runHourly();

    /**
     * 批量发放预览：解析发放对象，返回人数、总金额、样例和没匹配上的手机号，以及确认用的预览令牌（15 分钟有效）
     */
    Map<String, Object> previewBatch(PortalVoucherBatchBo bo);

    /**
     * 确认发放：按预览时的名单在后台逐个发券，返回批次号
     */
    String confirmBatch(String previewToken);

    PageResult<PortalVoucherBatchVo> queryBatches(PageQuery pageQuery);

    /**
     * 服务重启后续发没发完的批次
     */
    void resumeBatches();

    /**
     * 券补报表：时间段内（含首尾两天）按版本、券种统计；edition 为空时全部版本，最后一行是合计
     */
    List<PortalVoucherReportVo> report(LocalDate start, LocalDate end, String edition);

    /**
     * 门户审核通过时自动发券：找开启了这个时机、且开启时间早于审核时间的规则，给这个平台用户各发一张（同一来源只发一次）。
     * 返回发放说明（没发返回 null）
     *
     * @param trigger 时机（park_settle / edu_student / edu_settle）
     * @param refKey  来源（如 park:settle:申请ID）
     */
    String issueForEvent(String trigger, String refKey, Long platformUserId, LocalDateTime auditTime);

    /**
     * 这个平台用户现在可用的算力券
     */
    List<PortalVoucherVo> computeVouchersOf(Long platformUserId);

}
