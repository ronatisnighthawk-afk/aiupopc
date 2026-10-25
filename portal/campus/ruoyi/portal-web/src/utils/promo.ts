import { reportPromoVisit } from '@/api/office';

/**
 * 推广链接来源：任何页面带 ?ref=渠道编码 进来时记下编码（30 天有效），
 * 之后的「了解产品」点击和试用 / 采购咨询都会带上它，后台按渠道统计。
 */
const KEY = 'aiup_ref';
const TTL = 30 * 24 * 3600 * 1000;
const CODE = /^[A-Za-z0-9_-]{2,32}$/;

export function captureRef(ref: unknown, page: string) {
  const code = Array.isArray(ref) ? ref[0] : ref;
  if (typeof code !== 'string' || !CODE.test(code)) {
    return;
  }
  try {
    localStorage.setItem(KEY, JSON.stringify({ code, at: Date.now() }));
    // 同一会话同一编码只报一次访问
    const reported = `${KEY}_reported_${code}`;
    if (!sessionStorage.getItem(reported)) {
      sessionStorage.setItem(reported, '1');
      reportPromoVisit(code, page).catch(() => undefined);
    }
  } catch {
    // 浏览器禁用存储时不统计
  }
}

export function currentRef(): string | undefined {
  try {
    const saved = JSON.parse(localStorage.getItem(KEY) || 'null');
    if (saved && CODE.test(saved.code) && Date.now() - saved.at < TTL) {
      return saved.code;
    }
  } catch {
    // 忽略损坏的记录
  }
  return undefined;
}
