-- 校园版 Token 平台（new-api）品牌：系统名、logo、页脚、首页、关于页、文档链接
-- __PORTAL_HOST__ / __API_HOST__ / __ICP__ 由 deploy-campus.sh 按 config.env 替换后执行
insert into public.options (key, value) values
  ('SystemName', $$AIupOPC 校园 Token 超市$$),
  ('Logo', $$https://__PORTAL_HOST__/favicon.svg$$),
  ('ServerAddress', $$https://__API_HOST__$$),
  ('HomePageContent', $$https://__PORTAL_HOST__/token-home.html$$),
  ('general_setting.docs_link', $$https://__PORTAL_HOST__/developer$$),
  ('Footer', $$<div style="text-align:center;font-size:13px;color:#8a94a6;line-height:2">© 2026 AIupOPC 校园社区 · <a href="https://__PORTAL_HOST__" target="_blank" style="color:#2a6df4">社区门户</a> · <a href="https://__PORTAL_HOST__/developer" target="_blank" style="color:#2a6df4">接入文档</a> · <a href="https://__PORTAL_HOST__/models" target="_blank" style="color:#2a6df4">模型超市</a> · <a href="https://beian.miit.gov.cn/" target="_blank" style="color:#8a94a6">__ICP__</a></div>$$),
  ('About', $$<div style="max-width:860px;margin:0 auto;line-height:1.9">
<h2>关于 AIupOPC 校园 Token 超市</h2>
<p>Token 超市是 AIupOPC 校园社区「AI 工具箱」的一部分，为在校学生提供统一的大模型调用服务。</p>
<ul>
<li><b>统一接口：</b>兼容 OpenAI 规范，一个令牌调用文本、多模态、视频等全部模型；</li>
<li><b>按量计费：</b>按实际用量结算，每次调用都有明细；</li>
<li><b>学生额度：</b>完成学生认证后领取 AI 额度，练手不花自己的钱。</li>
</ul>
<p>学习路径、任务广场和作品集，请访问 <a href="https://__PORTAL_HOST__" target="_blank">AIupOPC 校园社区</a>。</p>
</div>$$)
on conflict (key) do update set value = excluded.value;
