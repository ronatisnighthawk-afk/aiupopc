// 后端接口：同源调用，登录态在 HttpOnly Cookie 里

export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.status = status;
  }
}

async function request(method, url, body, isForm = false) {
  const options = { method, credentials: 'same-origin', headers: {} };
  if (body !== undefined) {
    if (isForm) {
      options.body = body;
    } else {
      options.headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    }
  }
  let resp;
  try {
    resp = await fetch(url, options);
  } catch {
    throw new ApiError('网络连接失败，请检查网络后重试', 0);
  }
  let data = null;
  try {
    data = await resp.json();
  } catch {
    data = null;
  }
  if (!resp.ok) {
    const detail = data && (data.detail || data.message);
    const message = typeof detail === 'string' ? detail : Array.isArray(detail) ? '提交的内容不完整，请检查后重试' : `请求失败（${resp.status}）`;
    if (resp.status === 401) {
      window.dispatchEvent(new CustomEvent('studio:unauthorized'));
    }
    throw new ApiError(message, resp.status);
  }
  return data;
}

export const api = {
  get: url => request('GET', url),
  post: (url, body = {}) => request('POST', url, body),
  put: (url, body = {}) => request('PUT', url, body),
  del: url => request('DELETE', url),
  upload: (url, file) => {
    const form = new FormData();
    form.append('file', file);
    return request('POST', url, form, true);
  }
};

export function loginUrl(next) {
  const target = next || window.location.pathname + window.location.search;
  return `/auth/login?next=${encodeURIComponent(target)}`;
}
