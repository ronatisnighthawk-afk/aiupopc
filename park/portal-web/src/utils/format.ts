const palette = ['#2a6df4', '#10a88f', '#ff7a45', '#7a5af8', '#1b4fd0', '#0b7f6c', '#e0457b', '#5b6b8c'];

/** 是否是图片地址（否则按 Emoji / 文字处理） */
export const isImage = (value?: string) => !!value && /^(https?:)?\/\/|^data:image\//.test(value);

/** 根据文字生成固定的颜色 */
export const colorOf = (text = '') => {
  let hash = 0;
  for (const char of text) {
    hash = (hash * 31 + char.charCodeAt(0)) >>> 0;
  }
  return palette[hash % palette.length];
};

/** 取首字母 / 首字 */
export const initialOf = (text = '') => (text.trim()[0] || 'A').toUpperCase();

/** 价格去掉多余的 0 */
export const formatPrice = (value?: number | string | null) => {
  if (value === null || value === undefined || value === '') {
    return '-';
  }
  const num = Number(value);
  return Number.isFinite(num) ? String(Number(num.toFixed(4))) : String(value);
};

/** 只保留日期部分 */
export const formatDate = (value?: string) => (value ? value.slice(0, 10) : '');
