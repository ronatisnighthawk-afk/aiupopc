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
     * 批量生成兑换码，返回生成的兑换码
     */
    List<String> generate(int count, BigDecimal amount, String batchName, LocalDateTime expireTime, String remark);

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

}
