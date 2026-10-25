package org.dromara.portal.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 运营监测驾驶舱
 * <p>
 * 分布类数据的 name 是字典值，前端按字典转成文字。
 */
@Data
public class PortalCockpitVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 核心计数（与后台首页一致）
     */
    private PortalStatsVo totals;

    /**
     * 已入驻主体：产业方向分布（portal_opc_industry）
     */
    private List<NameValue> industryDist;

    /**
     * 已入驻主体：主体类型分布（portal_opc_entity_type）
     */
    private List<NameValue> entityDist;

    /**
     * 已入驻主体：入驻形式分布（portal_opc_settle_type）
     */
    private List<NameValue> settleTypeDist;

    /**
     * 近 12 周累计入驻数，name 为周一日期（MM-dd）
     */
    private List<NameValue> settleTrend;

    /**
     * 在架需求：类型分布（portal_job_type）
     */
    private List<NameValue> demandTypeDist;

    /**
     * 在架需求：产业方向分布（portal_student_track）
     */
    private List<NameValue> demandTrackDist;

    /**
     * 服务与合作申请：类型分布（portal_coop_type）
     */
    private List<NameValue> serviceTypeDist;

    /**
     * 服务与合作申请：处理状态分布（portal_coop_status）
     */
    private List<NameValue> serviceStatusDist;

    /**
     * 承接报名：处理状态分布（portal_job_apply_status）
     */
    private List<NameValue> matchStatusDist;

    /**
     * 最新动态
     */
    private List<Event> events;

    /**
     * Token 平台用量（近 30 天）
     */
    private TokenStats token;

    private LocalDateTime generatedAt;

    @Data
    public static class NameValue implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private String name;

        private Long value;

        public NameValue() {
        }

        public NameValue(String name, Long value) {
            this.name = name;
            this.value = value;
        }

    }

    @Data
    public static class Event implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private LocalDateTime time;

        /**
         * 入驻申请 / 承接报名 / 服务申请 / 需求发布
         */
        private String type;

        private String text;

        /**
         * 附加字典值：入驻与报名为状态，服务申请为类型，需求为需求类型
         */
        private String tag;

    }

    @Data
    public static class TokenStats implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 是否已接入 Token 平台
         */
        private boolean connected;

        private String message;

        /**
         * 近 30 天调用次数
         */
        private Long calls;

        /**
         * 近 30 天 Token 用量
         */
        private Long tokens;

        /**
         * 近 30 天消耗金额（元）
         */
        private BigDecimal amount;

        /**
         * 按模型的调用次数（前 6）
         */
        private List<NameValue> byModel;

        /**
         * 近 14 天每日调用次数与 Token 用量
         */
        private List<DailyUsage> byDay;

    }

    @Data
    public static class DailyUsage implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private String day;

        private Long calls;

        private Long tokens;

    }

}
