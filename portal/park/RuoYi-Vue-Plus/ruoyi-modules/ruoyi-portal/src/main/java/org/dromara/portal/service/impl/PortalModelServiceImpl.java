package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.PortalModel;
import org.dromara.portal.domain.bo.PortalModelBo;
import org.dromara.portal.domain.vo.PortalModelVo;
import org.dromara.portal.mapper.PortalModelMapper;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.IPortalModelService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 门户模型 服务层实现
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalModelServiceImpl implements IPortalModelService {

    private static final String ON_SHELF = "0";
    private static final String OFF_SHELF = "1";
    private static final String SOURCE_NEWAPI = "2";

    /**
     * 同步时 Token 平台已不再提供的模型会自动下架并写上这条说明；之后重新出现时据此自动恢复上架，
     * 管理员手动下架的模型不会被自动恢复
     */
    private static final String AUTO_OFF_NOTE = "Token 平台暂未提供该模型，已自动下架";

    /**
     * new-api 中 model_ratio = 1 对应 2 美元 / 百万 tokens
     */
    private static final BigDecimal RATIO_TO_USD_PER_MILLION = BigDecimal.valueOf(2);

    private static final Pattern VIDEO = Pattern.compile("seedance|video|kling|wan2|veo|sora|hailuo|vidu");
    private static final Pattern IMAGE = Pattern.compile("seedream|image|flux|dall-e|imagen|sdxl|midjourney");
    private static final Pattern EMBEDDING = Pattern.compile("embed|bge|rerank");
    private static final Pattern AUDIO = Pattern.compile("tts|asr|whisper|audio|speech");
    private static final Pattern MULTIMODAL = Pattern.compile("-vl|vision|omni|ocr|4o");

    /**
     * 表达式计价的第一档：tier("档位名", p * 输入单价 + c * 输出单价 + ...)，单价为美元/百万 tokens。
     * Token 超市的定价脚本把最便宜的一档（最短输入、闲时）放在第一个
     */
    private static final Pattern FIRST_TIER = Pattern.compile("tier\\(\"[^\"]*\",\\s*([^)]*)\\)");
    private static final Pattern PROMPT_COEF = Pattern.compile("(?<![a-z_])p \\* ([0-9.eE+-]+)");
    private static final Pattern COMPLETION_COEF = Pattern.compile("(?<![a-z_])c \\* ([0-9.eE+-]+)");

    private final PortalModelMapper baseMapper;
    private final PlatformClient platform;

    @Value("${portal.newapi.base-url:http://host.docker.internal:3000}")
    private String newApiBaseUrl;

    /**
     * 美元兑人民币汇率：new-api 内部按美元计价，同步时折算成人民币展示；设为 0 表示保留美元
     */
    @Value("${portal.newapi.usd-to-cny:7.3}")
    private BigDecimal usdToCny;

    @Override
    public PageResult<PortalModelVo> queryPageList(PortalModelBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalModel> lqw = new LambdaQueryWrapper<PortalModel>()
            .like(StringUtils.isNotBlank(bo.getModelName()), PortalModel::getModelName, bo.getModelName())
            .like(StringUtils.isNotBlank(bo.getDisplayName()), PortalModel::getDisplayName, bo.getDisplayName())
            .eq(StringUtils.isNotBlank(bo.getVendor()), PortalModel::getVendor, bo.getVendor())
            .eq(StringUtils.isNotBlank(bo.getModelType()), PortalModel::getModelType, bo.getModelType())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalModel::getStatus, bo.getStatus())
            .orderByAsc(PortalModel::getSort)
            .orderByDesc(PortalModel::getCreateTime);
        Page<PortalModelVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalModelVo queryById(Long modelId) {
        return baseMapper.selectVoById(modelId);
    }

    @Override
    public Boolean insertByBo(PortalModelBo bo) {
        checkModelNameUnique(bo.getModelName(), null);
        PortalModel add = MapstructUtils.convert(bo, PortalModel.class);
        if (StringUtils.isBlank(add.getSource())) {
            add.setSource("1");
        }
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setModelId(add.getModelId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(PortalModelBo bo) {
        checkModelNameUnique(bo.getModelName(), bo.getModelId());
        PortalModel update = MapstructUtils.convert(bo, PortalModel.class);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public List<PortalModelVo> queryOnShelfList(PortalModelBo bo, String keyword) {
        LambdaQueryWrapper<PortalModel> lqw = new LambdaQueryWrapper<PortalModel>()
            .eq(PortalModel::getStatus, ON_SHELF)
            .eq(StringUtils.isNotBlank(bo.getModelType()), PortalModel::getModelType, bo.getModelType())
            .eq(StringUtils.isNotBlank(bo.getVendor()), PortalModel::getVendor, bo.getVendor())
            .and(StringUtils.isNotBlank(keyword), w -> w
                .like(PortalModel::getModelName, keyword)
                .or().like(PortalModel::getDisplayName, keyword)
                .or().like(PortalModel::getDescription, keyword))
            .orderByAsc(PortalModel::getSort)
            .orderByDesc(PortalModel::getCreateTime);
        return baseMapper.selectVoList(lqw);
    }

    @Override
    public PortalModelVo queryOnShelfById(Long modelId) {
        PortalModel model = baseMapper.selectOne(new LambdaQueryWrapper<PortalModel>()
            .eq(PortalModel::getModelId, modelId)
            .eq(PortalModel::getStatus, ON_SHELF));
        return model == null ? null : MapstructUtils.convert(model, PortalModelVo.class);
    }

    @Override
    public List<PortalModelVo> queryRecommend(int limit) {
        return baseMapper.selectVoList(new LambdaQueryWrapper<PortalModel>()
            .eq(PortalModel::getStatus, ON_SHELF)
            .orderByDesc(PortalModel::getIsRecommend)
            .orderByAsc(PortalModel::getSort)
            .last("limit " + limit));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String syncFromNewApi() {
        if (platform.isRemote()) {
            // 园区版、校园版的模型目录由门户 nginx 直接读公共 AI 平台，平台负责同步，本站不再同步
            return "模型目录由公共 AI 平台统一同步，本站不再同步";
        }
        String url = StringUtils.removeEnd(newApiBaseUrl, "/") + "/api/pricing";
        Map<String, Object> resp;
        try {
            resp = RestClient.create().get()
                .uri(url)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {
                });
        } catch (Exception e) {
            log.warn("调用 new-api 失败: {}", url, e);
            throw new ServiceException("连接 new-api 失败，请检查地址 " + newApiBaseUrl + " 是否可访问");
        }
        if (resp == null || !Boolean.TRUE.equals(resp.get("success"))) {
            throw new ServiceException("new-api 返回异常，请确认模型定价接口可以匿名访问");
        }

        Map<Integer, String> vendorNames = new HashMap<>();
        if (resp.get("vendors") instanceof List<?> vendors) {
            for (Object item : vendors) {
                if (item instanceof Map<?, ?> vendor && vendor.get("id") instanceof Number id) {
                    vendorNames.put(id.intValue(), Objects.toString(vendor.get("name"), null));
                }
            }
        }

        BigDecimal rate = resolveUsdToCny();
        Set<String> seen = new HashSet<>();
        int added = 0;
        int updated = 0;
        int relisted = 0;
        if (resp.get("data") instanceof List<?> models) {
            for (Object item : models) {
                if (!(item instanceof Map<?, ?> pricing)) {
                    continue;
                }
                String modelName = Objects.toString(pricing.get("model_name"), "");
                if (StringUtils.isBlank(modelName)) {
                    continue;
                }
                seen.add(modelName);
                PortalModel model = baseMapper.selectOne(new LambdaQueryWrapper<PortalModel>()
                    .eq(PortalModel::getModelName, modelName));
                boolean isNew = model == null;
                if (isNew) {
                    model = new PortalModel();
                    model.setModelName(modelName);
                    model.setDisplayName(modelName);
                    model.setModelType(guessModelType(modelName));
                    model.setIsRecommend("N");
                    model.setSort(100);
                    model.setSource(SOURCE_NEWAPI);
                    model.setStatus(ON_SHELF);
                } else if (OFF_SHELF.equals(model.getStatus()) && AUTO_OFF_NOTE.equals(model.getPriceNote())) {
                    model.setStatus(ON_SHELF);
                    relisted++;
                }
                fillFromPricing(model, pricing, vendorNames, rate);
                if (isNew) {
                    baseMapper.insert(model);
                    added++;
                } else {
                    baseMapper.updateById(model);
                    updated++;
                }
                if (isExprBilling(pricing) && model.getInputPrice() == null) {
                    // 表达式计价取不到单价：清掉旧单价，门户显示价格说明（updateById 不会写入空值）
                    baseMapper.update(null, new LambdaUpdateWrapper<PortalModel>()
                        .eq(PortalModel::getModelId, model.getModelId())
                        .set(PortalModel::getInputPrice, null)
                        .set(PortalModel::getOutputPrice, null)
                        .set(PortalModel::getPriceUnit, null));
                }
            }
        }
        // Token 平台下线（或渠道停用）的同步模型自动下架；列表为空多半是接口异常，不动现有模型
        int delisted = seen.isEmpty() ? 0 : baseMapper.update(null, new LambdaUpdateWrapper<PortalModel>()
            .eq(PortalModel::getSource, SOURCE_NEWAPI)
            .eq(PortalModel::getStatus, ON_SHELF)
            .notIn(PortalModel::getModelName, seen)
            .set(PortalModel::getStatus, OFF_SHELF)
            .set(PortalModel::getPriceNote, AUTO_OFF_NOTE));
        return String.format("同步完成：新增 %d 个模型，更新 %d 个模型，自动下架 %d 个，恢复上架 %d 个",
            added, updated, delisted, relisted);
    }

    /**
     * 人民币汇率优先跟 Token 平台后台的设置走，保证门户和 Token 控制台显示的人民币价一致；
     * 取不到时用本地配置。本地配置为 0 表示保留美元，返回 null
     */
    private BigDecimal resolveUsdToCny() {
        if (usdToCny == null || usdToCny.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        try {
            Map<String, Object> status = RestClient.create().get()
                .uri(StringUtils.removeEnd(newApiBaseUrl, "/") + "/api/status")
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {
                });
            if (status != null && status.get("data") instanceof Map<?, ?> data) {
                BigDecimal rate = toDecimal(data.get("usd_exchange_rate"));
                if (rate != null && rate.compareTo(BigDecimal.ZERO) > 0) {
                    return rate;
                }
            }
        } catch (Exception e) {
            log.warn("读取 Token 平台汇率失败，使用本地配置 {}：{}", usdToCny, e.getMessage());
        }
        return usdToCny;
    }

    /**
     * 用 new-api 的定价信息补充模型：厂商、简介、标签只在为空时填充，价格每次覆盖
     */
    /**
     * 按模型标识推断类型（1文本 2多模态 3图像 4视频 5语音 6向量），同步进来的新模型先归好类，后台可再调整
     */
    static String guessModelType(String modelName) {
        String name = modelName.toLowerCase(Locale.ROOT);
        // 先判图片：万相系列图片模型（wan2.7-image）也带 wan2
        if (IMAGE.matcher(name).find()) {
            return "3";
        }
        if (VIDEO.matcher(name).find()) {
            return "4";
        }
        if (EMBEDDING.matcher(name).find()) {
            return "6";
        }
        if (AUDIO.matcher(name).find()) {
            return "5";
        }
        return MULTIMODAL.matcher(name).find() ? "2" : "1";
    }

    /**
     * new-api 的表达式计价（billing_mode = tiered_expr 等）：价格由表达式按用量分档计算，没有固定单价
     */
    private static boolean isExprBilling(Map<?, ?> pricing) {
        return Objects.toString(pricing.get("billing_mode"), "").endsWith("expr");
    }

    private void fillFromPricing(PortalModel model, Map<?, ?> pricing, Map<Integer, String> vendorNames, BigDecimal rate) {
        String vendor = pricing.get("vendor_id") instanceof Number vendorId ? vendorNames.get(vendorId.intValue()) : null;
        if (StringUtils.isBlank(vendor)) {
            vendor = Objects.toString(pricing.get("owner_by"), null);
        }
        if (StringUtils.isBlank(model.getVendor()) && StringUtils.isNotBlank(vendor)) {
            model.setVendor(vendor);
        }
        if (StringUtils.isBlank(model.getDescription())) {
            model.setDescription(Objects.toString(pricing.get("description"), null));
        }
        if (StringUtils.isBlank(model.getTags())) {
            model.setTags(Objects.toString(pricing.get("tags"), null));
        }

        boolean cny = rate != null;
        if (isExprBilling(pricing)) {
            BigDecimal[] tier = firstTierPrices(pricing.get("billing_expr"));
            if (tier == null) {
                model.setInputPrice(null);
                model.setOutputPrice(null);
                model.setPriceUnit(null);
                model.setPriceNote("阶梯计价，以 Token 控制台定价页为准");
                return;
            }
            model.setInputPrice(toCurrency(tier[0], rate));
            model.setOutputPrice(toCurrency(tier[1], rate));
            model.setPriceUnit(cny ? "元/百万tokens" : "美元/百万tokens");
            model.setPriceNote("阶梯计价（按输入长度或时段），此为最低档价格，以 Token 控制台定价页为准");
            return;
        }

        int quotaType = pricing.get("quota_type") instanceof Number type ? type.intValue() : 0;
        if (quotaType == 1) {
            model.setInputPrice(toCurrency(toDecimal(pricing.get("model_price")), rate));
            model.setOutputPrice(null);
            model.setPriceUnit(cny ? "元/次" : "美元/次");
        } else {
            BigDecimal ratio = toDecimal(pricing.get("model_ratio"));
            BigDecimal completionRatio = toDecimal(pricing.get("completion_ratio"));
            if (ratio != null) {
                BigDecimal input = ratio.multiply(RATIO_TO_USD_PER_MILLION);
                model.setInputPrice(toCurrency(input, rate));
                model.setOutputPrice(toCurrency(completionRatio == null ? input : input.multiply(completionRatio), rate));
            }
            model.setPriceUnit(cny ? "元/百万tokens" : "美元/百万tokens");
        }
        model.setPriceNote(cny
            ? String.format("同步自 new-api，按 1 美元 ≈ %s 元折算，未含分组倍率", rate.stripTrailingZeros().toPlainString())
            : "同步自 new-api，未含分组倍率");
    }

    /**
     * 表达式第一档的输入、输出单价（美元/百万 tokens）；Seedance 这类按次或按用量字段计价的表达式取不到，返回 null
     */
    static BigDecimal[] firstTierPrices(Object expr) {
        Matcher tier = FIRST_TIER.matcher(Objects.toString(expr, ""));
        if (!tier.find()) {
            return null;
        }
        Matcher prompt = PROMPT_COEF.matcher(tier.group(1));
        Matcher completion = COMPLETION_COEF.matcher(tier.group(1));
        if (!prompt.find() || !completion.find()) {
            return null;
        }
        return new BigDecimal[]{new BigDecimal(prompt.group(1)), new BigDecimal(completion.group(1))};
    }

    /**
     * 美元价格按汇率折算成人民币（rate 为 null 时保留美元），保留 4 位小数
     */
    private static BigDecimal toCurrency(BigDecimal usd, BigDecimal rate) {
        if (usd == null) {
            return null;
        }
        return (rate != null ? usd.multiply(rate) : usd).setScale(4, RoundingMode.HALF_UP);
    }

    private static BigDecimal toDecimal(Object value) {
        return value instanceof Number number ? new BigDecimal(number.toString()) : null;
    }

    private void checkModelNameUnique(String modelName, Long excludeId) {
        boolean exists = baseMapper.exists(new LambdaQueryWrapper<PortalModel>()
            .eq(PortalModel::getModelName, modelName)
            .ne(excludeId != null, PortalModel::getModelId, excludeId));
        if (exists) {
            throw new ServiceException("模型标识 " + modelName + " 已存在");
        }
    }

}
