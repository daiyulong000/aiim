const $ = (id) => document.getElementById(id);

document.querySelectorAll('.tab').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.tab').forEach((b) => b.classList.remove('active'));
    document.querySelectorAll('.panel').forEach((p) => p.classList.remove('active'));
    btn.classList.add('active');
    $('panel-' + btn.dataset.tab).classList.add('active');
    if (btn.dataset.tab === 'data') loadHotelData();
  });
});

async function post(path, body) {
  const res = await fetch(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  });
  const text = await res.text();
  if (!res.ok) throw new Error('HTTP ' + res.status + ' ' + text);
  return text ? JSON.parse(text) : null;
}

function show(el, data) {
  el.textContent = typeof data === 'string' ? data : JSON.stringify(data, null, 2);
}

async function sendChat() {
  const el = $('chat-result');
  el.textContent = '请求中...';
  try {
    const r = await post('/api/ai/chat', { message: $('chat-input').value });
    show(el, r.answer);
  } catch (e) { show(el, e.message); }
}

async function sendStream() {
  const el = $('stream-result');
  el.textContent = '';
  try {
    const res = await fetch('/api/ai/stream', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ message: $('stream-input').value })
    });
    if (!res.ok) throw new Error('HTTP ' + res.status + ' ' + await res.text());
    const reader = res.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split('\n');
      buffer = lines.pop();
      for (const line of lines) {
        if (line.startsWith('data:')) el.textContent += line.slice(5).trim();
      }
    }
    if (buffer.startsWith('data:')) el.textContent += buffer.slice(5).trim();
    if (!el.textContent) el.textContent = '(无流式内容)';
  } catch (e) { show(el, e.message); }
}

async function sendTemplate() {
  $('tpl-prompt').textContent = '请求中...';
  $('tpl-result').textContent = '请求中...';
  try {
    const r = await post('/api/ai/prompt-template', {
      guestName: $('tpl-guest').value,
      roomType: $('tpl-room').value,
      nights: Number($('tpl-nights').value),
      occasion: $('tpl-occasion').value
    });
    show($('tpl-prompt'), r.renderedPrompt);
    show($('tpl-result'), r.answer);
  } catch (e) { show($('tpl-result'), e.message); }
}

async function sendRecommend() {
  const el = $('rec-result');
  el.textContent = '请求中...';
  try {
    const r = await post('/api/ai/recommend', {
      query: $('rec-query').value,
      guests: Number($('rec-guests').value),
      budget: Number($('rec-budget').value)
    });
    show(el, r);
  } catch (e) { show(el, e.message); }
}

let memoryLog = [];
async function sendMemory() {
  const el = $('mem-result');
  el.textContent = '请求中...';
  try {
    const msg = $('mem-input').value;
    const r = await post('/api/ai/memory', { sessionId: $('mem-session').value, message: msg });
    memoryLog.push('我：' + msg, 'AI：' + r.answer);
    show(el, memoryLog.join('\n\n'));
    $('mem-input').value = '';
  } catch (e) { show(el, e.message); }
}

async function sendAgent() {
  $('agent-tools').textContent = '请求中...';
  $('agent-result').textContent = '请求中...';
  try {
    const r = await post('/api/ai/agent', { message: $('agent-input').value });
    show($('agent-tools'), r.toolCalls);
    show($('agent-result'), r.answer);
  } catch (e) { show($('agent-result'), e.message); }
}

async function sendRag() {
  $('rag-result').textContent = '请求中...';
  $('rag-hits').textContent = '请求中...';
  try {
    const message = $('rag-input').value;
    const r = await post('/api/ai/rag', { message });
    show($('rag-result'), r.answer);
    const hits = await post('/api/ai/rag/search', { message });
    show($('rag-hits'), hits.map((h, i) =>
      `#${i + 1} [${h.metadata.title}] 相似度=${Number(h.score).toFixed(3)}\n${h.content}`
    ).join('\n\n'));
  } catch (e) { show($('rag-result'), e.message); }
}

async function loadHotelData() {
  try {
    const rooms = await (await fetch('/api/hotel/rooms')).json();
    const bookings = await (await fetch('/api/hotel/bookings')).json();
    show($('hotel-rooms'), rooms.map(r =>
      `${r.id} ${r.name} ¥${r.pricePerNight}/晚 可住${r.capacity}人 ${r.available ? '可订' : '已订'} [${r.amenities.join('、')}]`
    ).join('\n'));
    show($('hotel-bookings'), bookings.length
      ? bookings.map(b => `${b.id} ${b.roomName} ${b.guestName} ${b.nights}晚 ¥${b.totalPrice} ${b.status}`).join('\n')
      : '暂无订单');
  } catch (e) { show($('hotel-rooms'), e.message); }
}

async function createBooking() {
  try {
    const r = await post('/api/hotel/bookings', {
      roomId: $('bk-room').value,
      guestName: $('bk-guest').value,
      nights: Number($('bk-nights').value)
    });
    alert('预订成功：' + r.id + ' 总计 ¥' + r.totalPrice);
    await loadHotelData();
  } catch (e) { alert('预订失败：' + e.message); }
}

fetch('/api/ai/status').then(r => r.json()).then(s => {
  $('modeBadge').textContent = '当前模式：' + s.mode + ' · ' + s.description;
}).catch(() => { $('modeBadge').textContent = '状态获取失败'; });
