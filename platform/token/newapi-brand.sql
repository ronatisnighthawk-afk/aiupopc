-- AIupOPC 模型聚合平台（new-api，api.aiupopc.cn，冀ICP备2026006567号-2）品牌：AI 平台、园区版、校园版共用。
-- 2026-10-26 起对用户开放：用 AIupOPC 账号一键登录（OIDC，AI 平台是登录方，配置由 deploy-platform.sh 写入）；
-- 注册和充值都在 AI 平台（兑换码或对公采购），钱包页的充值链接（TopUpLink）指向 AI 平台「我的 → 钱包与券」；
-- 控制台钱包页自带的兑换码输入由 community-ui 的样式隐藏（兑换码只在 AI 平台用，2026-10-26 起）。
-- 首页内容（HomePageContent）是 community-ui 提供的 token-home.html，源文件在本目录，deploy-token.sh brand 时一起部署。
-- 文案不放厂商标识、授权类表述和价格数字。new-api 每 60 秒重新加载一次配置，写入后约一分钟生效。
insert into public.options (key, value) values
  ('SystemName', $$AIupOPC 模型聚合平台$$),
  ('Logo', $$https://aiupopc.cn/favicon.svg$$),
  ('ServerAddress', $$https://api.aiupopc.cn$$),
  ('HomePageContent', $$https://park.aiupopc.cn/token-home.html$$),
  ('general_setting.docs_link', $$https://ai.aiupopc.cn/models$$),
  ('TopUpLink', $$https://ai.aiupopc.cn/user?tab=wallet$$),
  -- 用户可选分组只留 default（2026-10-27）：new-api 自带的 vip 组没有任何渠道，选到它模型列表就是空的
  ('UserUsableGroups', $${"default":"默认分组"}$$),
  ('Footer', $$<div style="text-align:center;font-size:13px;color:#8a94a6;line-height:2">© 2026 AIupOPC 模型聚合平台 · <a href="https://ai.aiupopc.cn" target="_blank" style="color:#2a6df4">AIupOPC AI 平台</a> · <a href="https://ai.aiupopc.cn/register" target="_blank" style="color:#2a6df4">注册账号</a> · <a href="https://ai.aiupopc.cn/user?tab=wallet" target="_blank" style="color:#2a6df4">充值</a> · <a href="https://ai.aiupopc.cn/models" target="_blank" style="color:#2a6df4">接入指南</a> · <a href="https://beian.miit.gov.cn/" target="_blank" style="color:#8a94a6">冀ICP备2026006567号-2</a></div>$$),
  ('About', $$<div style="max-width:860px;margin:0 auto;line-height:1.9">
<h2>关于 AIupOPC 模型聚合平台</h2>
<p>AIupOPC 模型聚合平台是 AIupOPC AI 平台的统一模型调用服务，AI 平台、园区版和校园版共用。兼容 OpenAI 接口，一个令牌调用平台接入的国产主流大模型。</p>
<ul>
<li><b>统一接口：</b>兼容 OpenAI 规范，一个令牌调用文本、多模态、图像、视频等模型；</li>
<li><b>自助管理：</b>自己创建 API Key、查看用量明细，在控制台的在线体验里直接试用模型；</li>
<li><b>账号与充值：</b>用 AIupOPC 账号一键登录；注册和充值在 AI 平台完成（兑换码或对公采购），余额与 AI 平台、园区版、校园版共用。</li>
</ul>
<p>注册账号、充值和查看接入指南，请访问 <a href="https://ai.aiupopc.cn" target="_blank">AIupOPC AI 平台</a>。</p>
</div>$$)
on conflict (key) do update set value = excluded.value;
