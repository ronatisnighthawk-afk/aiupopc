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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 门户模型 服务层实现
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalModelServiceImpl implements IPortalModelService {

    private static final String ON_SHELF = "0";

    /**
     * new-api 中 model_ratio = 1 对应 2 美元 / 百万 tokens
     */
    private static final BigDecimal RATIO_TO_USD_PER_MILLION = BigDecimal.valueOf(2);

    private static final Pattern VIDEO = Pattern.compile("seedance|video|kling|wan2|veo|sora|hailuo|vidu");
    private static final Pattern IMAGE = Pattern.compile("seedream|image|flux|dall-e|imagen|sdxl|midjourney");
    private static final Pattern EMBEDDING = Pattern.compile("embed|bge|rerank");
    private static final Pattern AUDIO = Pattern.compile("tts|asr|whisper|audio|speech");
    private static final Pattern MULTIMODAL = Pattern.compile("-vl|vision|omni|4o");

    private final PortalModelMapper baseMapper;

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

        int added = 0;
        int updated = 0;
        if (resp.get("data") instanceof List<?> models) {
            for (Object item : models) {
                if (!(item instanceof Map<?, ?> pricing)) {
                    continue;
                }
                String modelName = Objects.toString(pricing.get("model_name"), "");
                if (StringUtils.isBlank(modelName)) {
                    continue;
                }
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
                    model.setSource("2");
                    model.setStatus(ON_SHELF);
                }
                fillFromPricing(model, pricing, vendorNames);
                if (isNew) {
                    baseMapper.insert(model);
                    added++;
                } else {
                    baseMapper.updateById(model);
                    updated++;
                }
                if (isExprBilling(pricing)) {
                    // 表达式计价没有固定单价：清掉旧单价，门户显示价格说明（updateById 不会写入空值）
                    baseMapper.update(null, new LambdaUpdateWrapper<PortalModel>()
                        .eq(PortalModel::getModelId, model.getModelId())
                        .set(PortalModel::getInputPrice, null)
                        .set(PortalModel::getOutputPrice, null)
                        .set(PortalModel::getPriceUnit, null));
                }
            }
        }
        return String.format("同步完成：新增 %d 个模型，更新 %d 个模型", added, updated);
    }

    /**
     * 用 new-api 的定价信息补充模型：厂商、简介、标签只在为空时填充，价格每次覆盖
     */
    /**
     * 按模型标识推断类型（1文本 2多模态 3图像 4视频 5语音 6向量），同步进来的新模型先归好类，后台可再调整
     */
    static String guessModelType(String modelName) {
        String name = modelName.toLowerCase(Locale.ROOT);
        if (VIDEO.matcher(name).find()) {
            return "4";
        }
        if (IMAGE.matcher(name).find()) {
            return "3";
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

    private void fillFromPricing(PortalModel model, Map<?, ?> pricing, Map<Integer, String> vendorNames) {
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

        if (isExprBilling(pricing)) {
            model.setInputPrice(null);
            model.setOutputPrice(null);
            model.setPriceUnit(null);
            model.setPriceNote("阶梯计价，以 Token 控制台定价页为准");
            return;
        }

        boolean cny = usdToCny != null && usdToCny.compareTo(BigDecimal.ZERO) > 0;
        int quotaType = pricing.get("quota_type") instanceof Number type ? type.intValue() : 0;
        if (quotaType == 1) {
            model.setInputPrice(toCurrency(toDecimal(pricing.get("model_price")), cny));
            model.setOutputPrice(null);
            model.setPriceUnit(cny ? "元/次" : "美元/次");
        } else {
            BigDecimal ratio = toDecimal(pricing.get("model_ratio"));
            BigDecimal completionRatio = toDecimal(pricing.get("completion_ratio"));
            if (ratio != null) {
                BigDecimal input = ratio.multiply(RATIO_TO_USD_PER_MILLION);
                model.setInputPrice(toCurrency(input, cny));
                model.setOutputPrice(toCurrency(completionRatio == null ? input : input.multiply(completionRatio), cny));
            }
            model.setPriceUnit(cny ? "元/百万tokens" : "美元/百万tokens");
        }
        model.setPriceNote(cny
            ? String.format("同步自 new-api，按 1 美元 ≈ %s 元折算，未含分组倍率", usdToCny.stripTrailingZeros().toPlainString())
            : "同步自 new-api，未含分组倍率");
    }

    /**
     * 美元价格按汇率折算成人民币，保留 4 位小数
     */
    private BigDecimal toCurrency(BigDecimal usd, boolean cny) {
        if (usd == null) {
            return null;
        }
        return (cny ? usd.multiply(usdToCny) : usd).setScale(4, RoundingMode.HALF_UP);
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
