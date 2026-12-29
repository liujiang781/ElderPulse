import assert from 'node:assert/strict'

// 仅在当前轮新建的隔离样例库运行，依赖并发测试专用的 100 位老人。
const base = new URL(process.env.ELDERPULSE_TEST_URL)
const password = process.env.ELDERPULSE_TEST_PASSWORD
assert.ok(['127.0.0.1', 'localhost'].includes(base.hostname) && password)
async function request(path, token, body) {
  const res = await fetch(new URL('/api' + path, base), {
    method: body ? 'POST' : 'GET',
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: 'Bearer ' + token }) },
    body: JSON.stringify(body), signal: AbortSignal.timeout(15000), redirect: 'error'
  })
  const json = await res.json()
  assert.equal(json.code, res.ok ? 0 : res.status)
  return { status: res.status, data: json.data }
}
async function login(username) {
  const { status, data } = await request('/auth/login', null, { username, password })
  assert.equal(status, 200)
  return data
}
const accounts = []
for (let i = 0; i < 100; i += 5) {
  accounts.push(...await Promise.all(Array.from({ length: 5 }, (_, j) => login('ep_load_' + (i + j)))))
}
assert.equal(new Set(accounts.map(a => a.userId)).size, 100)
const body = { metric: 'SYS_BP', unit: 'mmHg', value: 141, measuredAt: '2025-05-01T10:00:00+08:00' }
const start = performance.now()
await Promise.all(accounts.map(async ({ accessToken, userId }) => {
  const path = '/elders/' + userId
  const result = await request(path + '/records', accessToken, body)
  assert.equal(result.status, 200)
  assert.equal(result.data.source, 'ELDER')
  const stats = await request(path + '/stats?metric=SYS_BP&start=2025-05-01&end=2025-05-02', accessToken)
  assert.equal(stats.status, 200)
  assert.equal(stats.data.count, 1)
  assert.equal(stats.data.average, 141)
}))
console.log('100 distinct users write + read passed, ms', Math.round(performance.now() - start))
const users = await Promise.all(['doc_zhang', 'family_chen'].map(login))
const results = await Promise.all(users.map(u => request('/elders/3/records', u.accessToken, body)))
assert.deepEqual(results.map(r => r.status).sort(), [200, 409])
console.log('same measurement across roles: 200 + 409')
