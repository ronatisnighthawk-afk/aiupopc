import { site } from '@/config/site';

/**
 * Token 超市的工具接入文档（AI 平台 /docs、/docs/:id）。
 * 每个工具的配置都在 2026-10-27 用真实请求验证过对应的接口格式（OpenAI Chat、Claude Messages、OpenAI Responses，含流式与工具调用）；
 * 改模型推荐前先跑一遍同样的验证。文案不放厂商标识、授权类表述和价格数字。
 */

/** OpenAI 兼容接口地址（带 /v1） */
export const openaiBase = site.apiBaseUrl;
/** Claude 兼容接口地址（不带 /v1，Claude Code 会自己拼 /v1/messages） */
export const claudeBase = site.apiBaseUrl.replace(/\/v1\/?$/, '');

export interface DocStep {
  title: string;
  text?: string;
  code?: string;
  /** 代码块上方的小标题，如文件路径 */
  codeLabel?: string;
}

export interface ToolDoc {
  id: string;
  name: string;
  /** 卡片上的一句话 */
  summary: string;
  /** 适合谁 / 用在哪 */
  kind: string;
  /** 用的接口格式 */
  protocol: string;
  /** 推荐模型（模型标识） */
  models: string[];
  steps: DocStep[];
  tips?: string[];
}

/** 推荐模型（2026-10-27 实测工具调用可用） */
export const modelGuide = [
  { use: '写代码、改 Bug', models: ['qwen3-coder-flash', 'deepseek-v4-pro', 'kimi-k2.7-code'], note: 'Coder Flash 速度快；V4 Pro 适合复杂推理；Kimi 只有思考模式' },
  { use: '日常对话、写作', models: ['qwen3.8-flash', 'deepseek-flash'], note: '速度快、成本低，适合高频调用' },
  { use: '复杂任务、长文', models: ['qwen3.8-max'], note: '旗舰模型，推理和长文写作更强' },
  { use: '看图、识别文字', models: ['qwen3-vl-plus', 'qwen3.5-ocr'], note: '图文问答、票据和文档识别' }
];

export const toolDocs: ToolDoc[] = [
  {
    id: 'cherry-studio',
    name: 'Cherry Studio',
    summary: '桌面对话客户端，几步填好就能和全部模型对话。',
    kind: '桌面客户端 · Windows / Mac',
    protocol: 'OpenAI 兼容',
    models: ['qwen3.8-flash', 'deepseek-flash', 'qwen3.8-max', 'qwen3-vl-plus'],
    steps: [
      { title: '打开模型服务', text: '左下角「设置」→「模型服务」→ 列表底部点「添加」。' },
      { title: '新建服务', text: '提供商名称填「AIupOPC」，提供商类型选「OpenAI」，点确定。' },
      { title: '填密钥和地址', text: 'API 密钥填你在控制台「令牌」里建的 Key；API 地址填下面这个（Cherry Studio 会自动补上 /v1）。', code: claudeBase },
      { title: '添加模型', text: '点「管理」从列表里勾选模型（或点「添加」手动填模型标识），再点「检测」确认连通，最后打开右上角的开关。' }
    ],
    tips: ['对话页顶部切换模型；同一个 Key 能用平台上的全部模型。', '其他支持 OpenAI 兼容接口的工具（Chatbox、Dify、LobeChat 等）都按这个方式填写。']
  },
  {
    id: 'claude-code',
    name: 'Claude Code',
    summary: '终端里的编程助手，接上国产编程模型照样写代码、改项目。',
    kind: '命令行编程工具 · Windows / Mac / Linux',
    protocol: 'Claude 兼容（/v1/messages）',
    models: ['qwen3-coder-flash', 'deepseek-v4-pro', 'kimi-k2.7-code', 'qwen3.8-flash'],
    steps: [
      { title: '安装', text: '已安装可跳过。需要 Node.js 18 以上。', code: 'npm install -g @anthropic-ai/claude-code' },
      {
        title: '写配置',
        text: '把下面内容写进用户目录下的 .claude/settings.json（没有就新建；Windows 是 C:\\Users\\你的用户名\\.claude\\settings.json）。模型名可以换成推荐列表里的其他编程模型。',
        codeLabel: '~/.claude/settings.json',
        code: JSON.stringify(
          {
            env: {
              ANTHROPIC_BASE_URL: claudeBase,
              ANTHROPIC_AUTH_TOKEN: 'sk-你的令牌',
              ANTHROPIC_MODEL: 'qwen3-coder-flash',
              ANTHROPIC_DEFAULT_SONNET_MODEL: 'qwen3-coder-flash',
              ANTHROPIC_DEFAULT_OPUS_MODEL: 'deepseek-v4-pro',
              ANTHROPIC_DEFAULT_HAIKU_MODEL: 'qwen3.8-flash',
              CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC: '1'
            }
          },
          null,
          2
        )
      },
      { title: '启动', text: '进入项目目录运行下面的命令，直接开始提问；不需要登录 Anthropic 账号。', code: 'claude' }
    ],
    tips: [
      '地址填到域名为止，不要带 /v1。',
      '在 Claude Code 里输入 /model 可以在上面配置的几个模型之间切换。',
      'CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC 关掉遥测和自动更新检查，国内网络下启动更快。'
    ]
  },
  {
    id: 'codex',
    name: 'Codex CLI',
    summary: '命令行编程代理，通过 Responses 接口接国产模型。',
    kind: '命令行编程工具 · Windows / Mac / Linux',
    protocol: 'OpenAI Responses（/v1/responses）',
    models: ['qwen3-coder-flash', 'deepseek-v4-pro', 'qwen3.8-max'],
    steps: [
      { title: '安装', text: '已安装可跳过。需要 Node.js 18 以上。', code: 'npm install -g @openai/codex' },
      {
        title: '写配置',
        text: '编辑用户目录下的 .codex/config.toml（没有就新建），加上一个自定义提供商。',
        codeLabel: '~/.codex/config.toml',
        code: [
          'model = "qwen3-coder-flash"',
          'model_provider = "aiupopc"',
          '',
          '[model_providers.aiupopc]',
          'name = "AIupOPC Token 超市"',
          `base_url = "${openaiBase}"`,
          'env_key = "AIUPOPC_API_KEY"',
          'wire_api = "responses"'
        ].join('\n')
      },
      {
        title: '设置令牌并启动',
        text: 'Mac / Linux 在终端执行（写进 ~/.zshrc 或 ~/.bashrc 可以长期生效）；Windows 用 PowerShell 执行 setx 后重开终端。',
        code: ['# Mac / Linux', 'export AIUPOPC_API_KEY="sk-你的令牌"', '', '# Windows PowerShell', 'setx AIUPOPC_API_KEY "sk-你的令牌"', '', 'codex'].join('\n')
      }
    ],
    tips: ['Kimi 编程模型暂不支持 Responses 接口，在 Codex 里请用推荐列表里的模型。', '换模型改 config.toml 里的 model，或启动时加参数 codex -m deepseek-v4-pro。']
  },
  {
    id: 'opencode',
    name: 'OpenCode',
    summary: '开源编程代理（终端和桌面版），新增一个 OpenAI 兼容的提供商即可。',
    kind: '编程代理 · 终端 / 桌面版',
    protocol: 'OpenAI 兼容',
    models: ['qwen3-coder-flash', 'deepseek-v4-pro', 'kimi-k2.7-code', 'qwen3.8-max'],
    steps: [
      {
        title: '写配置',
        text: '全局配置在 ~/.config/opencode/opencode.json，也可以放在项目根目录的 opencode.json。',
        codeLabel: 'opencode.json',
        code: JSON.stringify(
          {
            $schema: 'https://opencode.ai/config.json',
            provider: {
              aiupopc: {
                npm: '@ai-sdk/openai-compatible',
                name: 'AIupOPC Token 超市',
                options: { baseURL: openaiBase, apiKey: '{env:AIUPOPC_API_KEY}' },
                models: {
                  'qwen3-coder-flash': { name: '通义千问 Coder Flash' },
                  'deepseek-v4-pro': { name: 'DeepSeek V4 Pro' },
                  'kimi-k2.7-code': { name: 'Kimi K2.7 Code' },
                  'qwen3.8-max': { name: '通义千问 3.8 Max' }
                }
              }
            }
          },
          null,
          2
        )
      },
      { title: '设置令牌', text: '和 Codex 一样设置环境变量 AIUPOPC_API_KEY（也可以把 apiKey 直接写成令牌，但不要提交到代码仓库）。', code: 'export AIUPOPC_API_KEY="sk-你的令牌"' },
      { title: '选模型', text: '启动 opencode 后输入 /models，选「AIupOPC Token 超市」下的模型。桌面版在设置的「提供商」里能看到同一个提供商。', code: 'opencode' }
    ]
  },
  {
    id: 'cline',
    name: 'Cline（VS Code / Cursor 插件）',
    summary: '编辑器里的编程助手插件，选「OpenAI Compatible」填三项即可。',
    kind: '编辑器插件 · VS Code / Cursor / Trae',
    protocol: 'OpenAI 兼容',
    models: ['qwen3-coder-flash', 'deepseek-v4-pro', 'kimi-k2.7-code'],
    steps: [
      { title: '安装插件', text: '在编辑器的扩展市场搜索「Cline」安装（Roo Code 等同类插件的填法一样）。' },
      { title: '选择提供商', text: '打开 Cline 面板的设置，API Provider 选「OpenAI Compatible」。' },
      { title: '填写三项', text: 'Base URL 填下面的地址，API Key 填令牌，Model ID 填模型标识（如 qwen3-coder-flash），保存后即可使用。', code: openaiBase }
    ],
    tips: ['编程任务上下文较长、调用次数多，建议在控制台给这个 Key 单独设置额度，用量一目了然。']
  },
  {
    id: 'sdk',
    name: '代码里调用',
    summary: '自己的程序直接调：OpenAI 官方 SDK 改个地址就能用。',
    kind: 'Python / Node.js / 任意 HTTP',
    protocol: 'OpenAI 兼容',
    models: ['qwen3.8-flash', 'deepseek-flash', 'qwen3.8-max', 'qwen3-coder-flash'],
    steps: [
      {
        title: 'Python',
        codeLabel: 'pip install openai',
        code: [
          'from openai import OpenAI',
          '',
          `client = OpenAI(base_url="${openaiBase}", api_key="sk-你的令牌")`,
          'resp = client.chat.completions.create(',
          '    model="qwen3.8-flash",',
          '    messages=[{"role": "user", "content": "写一份周报提纲"}],',
          ')',
          'print(resp.choices[0].message.content)'
        ].join('\n')
      },
      {
        title: 'Node.js',
        codeLabel: 'npm install openai',
        code: [
          "import OpenAI from 'openai';",
          '',
          `const client = new OpenAI({ baseURL: '${openaiBase}', apiKey: 'sk-你的令牌' });`,
          'const resp = await client.chat.completions.create({',
          "  model: 'qwen3.8-flash',",
          "  messages: [{ role: 'user', content: '写一份周报提纲' }]",
          '});',
          'console.log(resp.choices[0].message.content);'
        ].join('\n')
      },
      {
        title: 'curl',
        code: [
          `curl ${openaiBase}/chat/completions \\`,
          '  -H "Authorization: Bearer sk-你的令牌" \\',
          '  -H "Content-Type: application/json" \\',
          '  -d \'{"model": "qwen3.8-flash", "messages": [{"role": "user", "content": "你好"}]}\''
        ].join('\n')
      }
    ],
    tips: ['支持流式输出（stream: true）和工具调用（tools），与 OpenAI 接口写法一致。', 'LangChain、LlamaIndex 等框架用它们的 OpenAI 组件，设置 base_url 和 api_key 即可。']
  }
];

export const findToolDoc = (id: string) => toolDocs.find(item => item.id === id);
