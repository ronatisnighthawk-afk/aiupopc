package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.vo.PortalApplyCenterVo;

import java.util.List;
import java.util.Map;

/**
 * 申请中心（公共 AI 平台）：AI 办公咨询、算力申请、采购与合作、门户推来的入驻申请 / 学生认证统一看
 */
public interface IPortalApplyCenterService {

    /**
     * 后台列表
     *
     * @param kind    类型（office / compute / coop / settle / student），空为全部
     * @param stage   处理阶段（todo / doing / done / closed），空为全部
     * @param source  来源（ai 平台自己 / park / edu），空为全部
     * @param keyword 标题、单位、电话
     */
    PageResult<PortalApplyCenterVo> queryPage(String kind, String stage, String source, String keyword, PageQuery pageQuery);

    /**
     * 各类型、各处理阶段的数量
     */
    Map<String, Map<String, Long>> stageCounts();

    /**
     * 用户的「我的申请」：四类合在一起，按提交时间倒序（不含内部跟进记录）
     */
    PageResult<PortalApplyCenterVo> queryMine(Long platformUserId, String kind, PageQuery pageQuery);

    /**
     * 收下门户推来的入驻申请 / 学生认证摘要；审核通过时按规则自动发券。
     * <p>
     * 幂等键是来源 source + 申请类型 kind + 门户申请号 extApplyId（表上的 uk_apply_summary，一份门户申请一行）。
     * 同一键再推、并且用户、标题、申请人、电话、状态、审核意见、提交时间、审核时间都没变：不再写行、不刷新「进入过门户」、
     * 不重复发券、不重复通知，返回里 duplicate 为 true（note、retry 与上次收下时一致）。
     * 审核通过但上次自动发券失败（说明里带「发放失败」）的重推例外，会再试一次发券。
     * 状态或审核时间变了（例如通过改驳回）仍更新摘要，并按原规则可以再通知一次。
     * <p>
     * 返回 note（发券说明，没发券为 null）、retry（发券失败，门户稍后重推）、duplicate（这次是不是重复推送）。
     *
     * @param source 来源版本（park / edu，调用方）
     */
    Map<String, Object> syncSummary(String source, SummaryBody body);

    /**
     * 记下平台用户进入过哪个门户（批量，门户启动时推一次本门户的统一认证关联）
     */
    int touchMembers(String source, List<Map<String, Object>> members);

    /**
     * 门户推来的摘要
     *
     * @param kind           settle / student
     * @param extApplyId     门户里的申请ID
     * @param extUserId      门户里的用户ID
     * @param platformUserId 平台用户ID（统一认证关联了才有）
     * @param title          标题
     * @param applicant      申请人
     * @param contactPhone   联系电话
     * @param status         状态（0待审核 1已通过 2已驳回 3已取消）
     * @param auditRemark    审核意见
     * @param submitTime     提交时间（yyyy-MM-dd HH:mm:ss）
     * @param auditTime      审核时间
     */
    record SummaryBody(String kind, Long extApplyId, Long extUserId, Long platformUserId, String title, String applicant,
                       String contactPhone, String status, String auditRemark, String submitTime, String auditTime) {
    }

}
