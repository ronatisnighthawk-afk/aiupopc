package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalRedeemCodeBo;
import org.dromara.portal.domain.vo.PortalRedeemCodeVo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 兑换码 服务层
 */
public interface IPortalRedeemService {

    PageResult<PortalRedeemCodeVo> queryPageList(PortalRedeemCodeBo bo, PageQuery pageQuery);

    /**
     * 批量生成兑换码，返回生成的兑换码。remark 是客户备注，同一次生成写入同一备注，参数名不变
     */
    List<String> generate(int count, BigDecimal amount, String batchName, LocalDateTime expireTime, String remark);

    /**
     * 按批次导出全部状态的兑换码 CSV（UTF-8，带 BOM）。未使用、已使用、已作废都包含。
     *
     * @param batchNo 批次号（1–32 位字母或数字）
     * @return CSV 字节（含 UTF-8 BOM）
     */
    byte[] exportBatchCsv(String batchNo);

    /**
     * 作废未使用的兑换码，返回作废数量
     */
    int voidCodes(Collection<Long> ids);

    /**
     * 删除未使用或已作废的兑换码（已使用的保留做对账），返回删除数量
     */
    int deleteCodes(Collection<Long> ids);

    /**
     * 门户用户兑换：金额充进自己的 Token 账号，返回面值和兑换后的余额
     */
    Map<String, Object> redeem(Long userId, String code);

    /**
     * 门户用户的兑换记录
     */
    PageResult<PortalRedeemCodeVo> queryMyPage(Long userId, PageQuery pageQuery);

    /**
     * 公共 AI 平台：其他版本门户的用户兑换，金额充进该用户在 Token 超市的账号，返回面值
     *
     * @param source       来源版本（park / edu）
     * @param extUserId    来源版本里的用户ID
     * @param userName     账号名称快照（运营后台展示用）
     * @param newapiUserId 该用户在 Token 超市的账号ID（来源版本开通的）
     */
    Map<String, Object> redeemExternal(String source, Long extUserId, String userName, Long newapiUserId, String code);

    /**
     * 公共 AI 平台：其他版本门户用户的兑换记录
     */
    PageResult<PortalRedeemCodeVo> queryExternalPage(String source, Long extUserId, PageQuery pageQuery);

}
