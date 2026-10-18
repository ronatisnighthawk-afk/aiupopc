'use strict';

const $ = (id) => document.getElementById(id);
const CATALOG = { groups: [], byId: {}, ratios: [] };
let PICKED = [];          // 本地选中的参考图 File[]
let POLL_TIMER = null;

/* ───────────────────────── 工具 ───────────────────────── */

const esc = (s) => String(s == null ? '' : s).replace(/[&<>"']/g,
  (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

function ago(ts) {
  const d = Math.max(0, Date.now() / 1000 - ts);
  if (d < 60) return Math.floor(d) + ' 秒前';
  if (d < 3600) return Math.floor(d / 60) + ' 分钟前';
  if (d < 86400) return Math.floor(d / 3600) + ' 小时前';
  return Math.floor(d / 86400) + ' 天前';
}

function msg(text, kind) {
  const el = $('gen-msg');
  el.textContent = text || '';
  el.className = 'msg' + (kind ? ' ' + kind : '');
}

async function api(url, opts) {
  const r = await fetch(url, opts);
  let body = null;
  try { body = await r.json(); } catch (_) { /* 非 JSON 响应 */ }
  if (!r.ok) throw new Error((body && (body.detail || body.error)) || ('HTTP ' + r.status));
  return body;
}

/* ───────────────────────── 模型 ───────────────────────── */

async function loadModels() {
  const data = await api('/api/models');
  CATALOG.groups = data.catalog;
  CATALOG.ratios = data.ratios;

  const sel = $('model');
  sel.innerHTML = '';
  data.catalog.forEach((g) => {
    const og = document.createElement('optgroup');
    og.label = g.group;
    g.models.forEach((m) => {
      CATALOG.byId[m.id] = m;
      const o = document.createElement('option');
      o.value = m.id;
      o.textContent = m.label + (m.badge ? '  · ' + m.badge : '');
      og.appendChild(o);
    });
    sel.appendChild(og);
  });

  $('ratio').innerHTML = '<option value="">默认</option>' +
    data.ratios.map((r) => `<option value="${r}">${r}</option>`).join('');

  sel.value = 'doubao-seedance-2-0-260128';
  onModelChange();
}

function onModelChange() {
  const m = CATALOG.byId[$('model').value];
  if (!m) return;

  $('model-note').textContent = m.note || '';

  $('duration').innerHTML = m.durations
    .map((d) => `<option value="${d}"${d === m.default_duration ? ' selected' : ''}>${d} 秒</option>`)
    .join('');

  // 即梦不吃 resolution，Seedance 才有
  const hasRes = m.resolutions && m.resolutions.length;
  $('res-field').style.display = hasRes ? '' : 'none';
  if (hasRes) {
    $('resolution').innerHTML = m.resolutions
      .map((r) => `<option value="${r}"${r === m.default_resolution ? ' selected' : ''}>${r}</option>`)
      .join('');
  } else {
    $('resolution').innerHTML = '';
  }

  // 固定镜头是 Ark 的参数，即梦没有
  $('camera-field').style.display = m.vendor === 'seedance' ? '' : 'none';

  const cap = m.max_images || 0;
  $('image-field').style.display = cap ? '' : 'none';
  $('image-cap').textContent = cap
    ? (m.requires_image ? `必填，最多 ${cap} 张` : `可选，最多 ${cap} 张`)
    : '';

  // 即梦 v30 系列按图片数量自动切 req_key，这个要讲清楚，不然用户不知道传 2 张是首尾帧
  $('order-hint').textContent = (m.vendor === 'jimeng' && cap >= 2)
    ? '顺序有意义：1 张 = 首帧，2 张 = 首帧 + 尾帧。'
    : (m.vendor === 'jimeng' ? '' : '多张图作为多模态参考，顺序即优先级。');

  if (PICKED.length > cap) { PICKED = PICKED.slice(0, cap); renderThumbs(); }
}

/* ───────────────────────── 参考图 ───────────────────────── */

function addFiles(files) {
  const m = CATALOG.byId[$('model').value];
  const cap = (m && m.max_images) || 0;
  for (const f of files) {
    if (!f.type.startsWith('image/')) continue;
    if (PICKED.length >= cap) { msg(`最多 ${cap} 张参考图`, 'err'); break; }
    PICKED.push(f);
  }
  renderThumbs();
}

function renderThumbs() {
  const box = $('thumbs');
  box.innerHTML = '';
  PICKED.forEach((f, i) => {
    const d = document.createElement('div');
    d.className = 'thumb';
    const url = URL.createObjectURL(f);
    d.innerHTML = `<img src="${url}" alt=""><span class="idx">${i + 1}</span>` +
                  `<button type="button" class="rm" data-i="${i}" title="移除">×</button>`;
    d.querySelector('img').onload = () => URL.revokeObjectURL(url);
    box.appendChild(d);
  });
  box.querySelectorAll('.rm').forEach((b) => {
    b.onclick = () => { PICKED.splice(+b.dataset.i, 1); renderThumbs(); };
  });
}

/* ───────────────────────── 生成 ───────────────────────── */

async function submitGen(e) {
  e.preventDefault();
  const btn = $('btn-gen');
  const m = CATALOG.byId[$('model').value];

  const fd = new FormData();
  fd.append('model', $('model').value);
  fd.append('prompt', $('prompt').value);
  fd.append('duration', $('duration').value);
  fd.append('resolution', $('resolution').value || '');
  fd.append('ratio', $('ratio').value || '');
  fd.append('seed', $('seed').value || '');
  fd.append('camera_fixed', $('camera_fixed').checked ? 'true' : 'false');
  fd.append('watermark', $('watermark').checked ? 'true' : 'false');
  fd.append('count', $('count').value);
  fd.append('image_urls', $('image_urls').value || '');
  if (m && m.max_images) PICKED.forEach((f) => fd.append('images', f, f.name));

  btn.disabled = true;
  btn.textContent = '提交中…';
  msg('');
  try {
    const res = await api('/api/generate', { method: 'POST', body: fd });
    const n = res.job_ids.length;
    msg(`已提交 ${n} 个任务${res.failed.length ? `，${res.failed.length} 个失败` : ''}，生成中…`, 'ok');
    await refresh();
    startPolling();
  } catch (err) {
    msg(String(err.message || err), 'err');
  } finally {
    btn.disabled = false;
    btn.textContent = '生成视频';
  }
}

/* ───────────────────────── 作品库 ───────────────────────── */

function statusTag(s) {
  if (s === 'succeeded' || s === 'success') return '<span class="tag tag-ok">已完成</span>';
  if (s === 'failed' || s === 'error') return '<span class="tag tag-err">失败</span>';
  if (s === 'pending') return '<span class="tag tag-run">排队中</span>';
  return '<span class="tag tag-run">生成中</span>';
}

function card(j) {
  const done = j.status === 'succeeded' || j.status === 'success';
  const failed = j.status === 'failed' || j.status === 'error';

  const head = done && j.play_url
    ? `<video src="${esc(j.play_url)}" controls preload="metadata" playsinline></video>`
    : `<div class="card-ph">${failed ? '⚠️ 生成失败' : '<div class="spinner"></div>'}` +
      `<span>${failed ? '' : '正在生成，通常 1–5 分钟'}</span></div>`;

  const meta = [];
  if (j.form && j.form.duration) meta.push(j.form.duration + 's');
  if (j.form && j.form.resolution) meta.push(j.form.resolution);
  if (j.form && j.form.ratio) meta.push(j.form.ratio);
  if (j.mode === 'i2v') meta.push('图生');
  if (j.mode === 'first_tail') meta.push('首尾帧');
  meta.push(ago(j.created_at));

  return `<div class="card" data-id="${j.id}">
    ${head}
    <div class="card-body">
      <div class="card-top">
        <span class="card-model">${esc(j.label || j.model)}</span>
        ${statusTag(j.status)}
      </div>
      ${j.prompt ? `<div class="card-prompt">${esc(j.prompt)}</div>` : ''}
      <div class="card-meta">${meta.map((x) => `<span>${esc(x)}</span>`).join('')}</div>
      ${j.error ? `<div class="card-err">${esc(j.error)}</div>` : ''}
      <div class="card-actions">
        ${done && j.play_url ? `<a class="btn" href="${esc(j.play_url)}" download>下载</a>` : ''}
        ${failed && j.task_id ? `<button class="btn act-resume" data-id="${j.id}">重试查询</button>` : ''}
        <button class="btn act-reuse" data-id="${j.id}">复用参数</button>
        <button class="btn act-del" data-id="${j.id}">删除</button>
      </div>
    </div>
  </div>`;
}

async function refresh() {
  let data;
  try {
    data = await api('/api/jobs?limit=200&status=' + encodeURIComponent($('filter').value));
  } catch (_) { return null; }

  const jobs = data.jobs;
  $('gallery').innerHTML = jobs.map(card).join('');
  $('empty').style.display = jobs.length ? 'none' : '';

  const s = data.stats;
  $('stats').textContent = s.total
    ? `共 ${s.total} 条 · 完成 ${s.succeeded || 0} · 失败 ${s.failed || 0}`
    : '';

  bindCards(jobs);
  return data;
}

function bindCards(jobs) {
  const map = {};
  jobs.forEach((j) => { map[j.id] = j; });

  document.querySelectorAll('.act-del').forEach((b) => {
    b.onclick = async () => {
      if (!confirm('删除这条记录和本地视频文件？')) return;
      await api('/api/jobs/' + b.dataset.id, { method: 'DELETE' });
      refresh();
    };
  });
  document.querySelectorAll('.act-resume').forEach((b) => {
    b.onclick = async () => {
      await api('/api/jobs/' + b.dataset.id + '/resume', { method: 'POST' });
      refresh();
      startPolling();
    };
  });
  document.querySelectorAll('.act-reuse').forEach((b) => {
    b.onclick = () => {
      const j = map[b.dataset.id];
      if (!j) return;
      $('model').value = j.model;
      onModelChange();
      $('prompt').value = j.prompt || '';
      const f = j.form || {};
      if (f.duration) $('duration').value = f.duration;
      if (f.resolution) $('resolution').value = f.resolution;
      if (f.ratio) $('ratio').value = f.ratio;
      if (f.seed) $('seed').value = f.seed;
      window.scrollTo({ top: 0, behavior: 'smooth' });
      msg('已载入该条参数（参考图需重新上传）', 'ok');
    };
  });
}

/* 有任务在跑就 3 秒刷一次，全跑完就停，别空转 */
function startPolling() {
  if (POLL_TIMER) return;
  POLL_TIMER = setInterval(async () => {
    const data = await refresh();
    if (data && data.polling === 0) { clearInterval(POLL_TIMER); POLL_TIMER = null; }
  }, 3000);
}

/* ───────────────────────── 设置 ───────────────────────── */

async function loadConfig() {
  const c = await api('/api/config');
  $('base_url').value = c.base_url || '';
  $('poll_interval').value = c.poll_interval;
  $('task_timeout').value = c.task_timeout;
  $('key-hint').textContent = c.api_key_set ? ('当前：' + c.api_key_hint + '（留空则不修改）') : '尚未设置';

  const pill = $('conn');
  if (!c.ready) {
    pill.className = 'pill pill-err';
    pill.textContent = '未配置 new-api';
    $('modal').classList.remove('hidden');
  } else {
    pill.className = 'pill pill-idle';
    pill.textContent = c.base_url.replace(/^https?:\/\//, '');
  }
  return c;
}

async function testConn() {
  const box = $('test-result');
  box.innerHTML = '测试中…';
  try {
    const r = await api('/api/config/test', { method: 'POST' });
    if (!r.ok) {
      box.innerHTML = `<span style="color:var(--err)">✗ ${esc(r.error)}</span>`;
      $('conn').className = 'pill pill-err';
      $('conn').textContent = '连接失败';
      return;
    }
    const okN = r.matched.length;
    let html = `<span style="color:var(--ok)">✓ 连通，上游共 ${r.total_models} 个模型</span><br>`;
    html += `本站点可用：<b>${okN}</b> / ${okN + r.missing.length}`;
    if (okN) html += '<br>' + r.matched.map((m) => `<code>${esc(m)}</code>`).join(' ');
    if (r.missing.length) {
      html += `<br><span style="color:var(--warn)">未在你的 new-api 启用（${r.missing.length}）：</span><br>` +
              r.missing.map((m) => `<code>${esc(m)}</code>`).join(' ') +
              '<br><small class="hint">去 new-api 渠道里把这些模型加进去即可。</small>';
    }
    box.innerHTML = html;
    $('conn').className = 'pill pill-ok';
    $('conn').textContent = `已连接 · ${okN} 个模型`;
  } catch (err) {
    box.innerHTML = `<span style="color:var(--err)">✗ ${esc(err.message)}</span>`;
  }
}

async function saveConfig() {
  const fd = new FormData();
  fd.append('base_url', $('base_url').value);
  fd.append('api_key', $('api_key').value);
  fd.append('poll_interval', $('poll_interval').value);
  fd.append('task_timeout', $('task_timeout').value);
  await api('/api/config', { method: 'POST', body: fd });
  $('api_key').value = '';
  await loadConfig();
  await testConn();
}

/* ───────────────────────── 启动 ───────────────────────── */

function wire() {
  $('model').onchange = onModelChange;
  $('gen-form').onsubmit = submitGen;
  $('filter').onchange = refresh;

  $('btn-settings').onclick = () => $('modal').classList.remove('hidden');
  $('btn-close').onclick = () => $('modal').classList.add('hidden');
  $('btn-test').onclick = testConn;
  $('btn-save').onclick = saveConfig;
  $('modal').onclick = (e) => { if (e.target === $('modal')) $('modal').classList.add('hidden'); };

  const dz = $('dropzone');
  dz.onclick = () => $('images').click();
  $('images').onchange = (e) => { addFiles(e.target.files); e.target.value = ''; };
  ['dragenter', 'dragover'].forEach((ev) =>
    dz.addEventListener(ev, (e) => { e.preventDefault(); dz.classList.add('over'); }));
  ['dragleave', 'drop'].forEach((ev) =>
    dz.addEventListener(ev, (e) => { e.preventDefault(); dz.classList.remove('over'); }));
  dz.addEventListener('drop', (e) => addFiles(e.dataTransfer.files));

  // Ctrl/Cmd + Enter 直接生成
  $('prompt').addEventListener('keydown', (e) => {
    if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') $('gen-form').requestSubmit();
  });
}

(async function init() {
  wire();
  await loadModels();
  const c = await loadConfig();
  await refresh();
  if (c.ready) { testConn(); startPolling(); }
})();
