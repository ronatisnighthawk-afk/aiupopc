// AIupOPC 对 AID 用户端的小补丁：构建时在 Docker 里执行，不改上游源码（以后 git pull 不会冲突）。
// 每处补丁都按原文精确匹配；上游改了这段代码时直接报错，提醒我们重新核对，而不是悄悄失效。
import { readFileSync, writeFileSync } from 'node:fs'

function patch(file, from, to, why) {
  const source = readFileSync(file, 'utf8')
  if (source.includes(to)) {
    console.log(`[patch] 已应用，跳过：${file}（${why}）`)
    return
  }
  if (!source.includes(from)) {
    throw new Error(`[patch] ${file} 里找不到要替换的原文，上游代码可能已变化，请重新核对补丁：${why}`)
  }
  writeFileSync(file, source.replace(from, to))
  console.log(`[patch] 已应用：${file}（${why}）`)
}

// 1. 常见问题允许未登录查看：前端默认拦截所有 /api/user/** 的匿名请求，但后端本来就允许匿名读取常见问题
patch(
  'utils/api.ts',
  "  '/api/user/skill/execution/catalog'\n])",
  "  '/api/user/skill/execution/catalog',\n  '/api/user/faq/list',\n  '/api/user/faq/detail'\n])",
  '常见问题匿名可读'
)

// 2. 没配置客服二维码时整块不显示（原来会显示一个空的占位框和「扫码加客服」）
patch(
  'components/home/FaqPanel.tsx',
  '          <footer className="help-center-page__footer">',
  '          {exchangeImageUrl ? (\n          <footer className="help-center-page__footer">',
  '未配置客服二维码时隐藏'
)
patch(
  'components/home/FaqPanel.tsx',
  '            <p className="help-center-page__qrcode-label">扫码加客服</p>\n          </footer>',
  '            <p className="help-center-page__qrcode-label">扫码加客服</p>\n          </footer>\n          ) : null}',
  '未配置客服二维码时隐藏（收尾）'
)
