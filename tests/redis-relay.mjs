import assert from 'node:assert/strict'
import { setTimeout as delay } from 'node:timers/promises'

// 在独立样例库中创建一条聊天消息。两个实例共用 MySQL、Redis 会话库和通知频道。
const password = process.env.ELDERPULSE_TEST_PASSWORD
assert.ok(password && process.env.ELDERPULSE_TEST_ISOLATED === 'true')
const port = name => {
  const n = Number(process.env[name])
  assert.ok(Number.isInteger(n) && n > 0 && n < 65536, name)
  return 'http://127.0.0.1:' + n
}
const a = port('EP_PORT_A'), b = port('EP_PORT_B')
assert.notEqual(a, b)
const sockets = [], tokens = []
async function api(base, path, body, token) {
  const response = await fetch(base + '/api' + path, {
    method: body ? 'POST' : 'GET', redirect: 'error', signal: AbortSignal.timeout(10000),
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: 'Bearer ' + token }) },
    body: JSON.stringify(body)
  })
  assert.equal(response.status, 200, path)
  const trace = response.headers.get('x-trace-id')
  assert.match(trace, /^[0-9a-f-]{36}$/)
  const result = await response.json()
  assert.equal(result.code, 0)
  return { data: result.data, trace }
}
async function login(username) {
  const { data } = await api(a, '/auth/login', { username, password })
  tokens.push(data.accessToken)
  return data.accessToken
}
async function subscribe(base, token) {
  const events = []
  const ws = new WebSocket(base.replace('http:', 'ws:') + '/ws/notifications')
  sockets.push(ws)
  await new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(Error('READY timeout')), 6000)
    ws.onopen = () => ws.send(token)
    ws.onmessage = ({data}) => {
      if (data === 'READY') { clearTimeout(timer); resolve() }
      else events.push(data)
    }
    ws.onerror = () => { clearTimeout(timer); reject(Error('WebSocket connection failed')) }
  })
  return events
}
try {
  const doctor = await login('doc_zhang'), family = await login('family_chen')
  const local = await subscribe(a, family), remote = await subscribe(b, family)
  const other = await subscribe(b, doctor)
  const {trace} = await api(a, '/conversations/5/messages?elderId=3',
    {type:'TEXT', text:'跨实例通知验证'}, doctor)
  for (let i=0; i<50 && (!local.length || !remote.length); i++) await delay(100)
  await delay(500)
  assert.deepEqual(local, ['MESSAGE'])
  assert.deepEqual(remote, ['MESSAGE'])
  assert.deepEqual(other, [])
  console.log('PASS local=1 remote=1 unrelated=0 traceId=' + trace)
} finally {
  for (const ws of sockets) ws.close()
  for (const token of tokens) await api(a, '/auth/logout', {}, token)
}
