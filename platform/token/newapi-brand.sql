-- AIupOPC Token 超市（new-api）品牌：园区/政府版与校园版共用，地址 api.aiupopc.cn（冀ICP备2026006567号-2）
insert into public.options (key, value) values
  ('SystemName', $$AIupOPC Token 超市$$),
  ('Logo', $$https://aiupopc.cn/favicon.svg$$),
  ('ServerAddress', $$https://api.aiupopc.cn$$),
  ('HomePageContent', $$https://park.aiupopc.cn/token-home.html$$),
  ('general_setting.docs_link', $$https://park.aiupopc.cn/developer$$),
  ('Footer', $$<div style="text-align:center;font-size:13px;color:#8a94a6;line-height:2">© 2026 AIupOPC · <a href="https://aiupopc.cn" target="_blank" style="color:#2a6df4">平台首页</a> · <a href="https://park.aiupopc.cn" target="_blank" style="color:#2a6df4">园区/政府版</a> · <a href="https://edu.aiupopc.cn" target="_blank" style="color:#2a6df4">校园版</a> · <a href="https://park.aiupopc.cn/developer" target="_blank" style="color:#2a6df4">接入文档</a> · <a href="https://beian.miit.gov.cn/" target="_blank" style="color:#8a94a6">冀ICP备2026006567号-2</a></div>$$),
  ('About', $$<div style="max-width:860px;margin:0 auto;line-height:1.9">
<h2>关于 AIupOPC Token 超市</h2>
<p>Token 超市是 AIupOPC「AI 能力中心」的统一模型调用平台，园区/政府版与校园版共用，为入驻 OPC、园区企业、开发者和在校学生提供统一的大模型调用服务。</p>
<ul>
<li><b>统一接口：</b>兼容 OpenAI 规范，一个令牌调用文本、多模态、图像、视频等全部模型；</li>
<li><b>按量计费：</b>按实际用量结算，每次调用都有明细，可按令牌分项目统计；</li>
<li><b>券补与额度：</b>入驻 OPC 领取的模型券、学生认证领取的 AI 额度，都直接充到账户里抵扣。</li>
</ul>
<p>入驻社区、领取额度、查看接入文档，请访问 <a href="https://park.aiupopc.cn" target="_blank">园区/政府版</a> 或 <a href="https://edu.aiupopc.cn" target="_blank">校园版</a>。</p>
</div>$$)
on conflict (key) do update set value = excluded.value;
