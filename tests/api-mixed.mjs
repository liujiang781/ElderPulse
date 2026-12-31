import assert from 'node:assert/strict'
import {setTimeout as pause} from 'node:timers/promises'

// 仅限全新隔离库。先导入 schema、seed 和 load-fixtures，单 IP 登录限额需容纳 100 人。
const base = new URL(process.env.ELDERPULSE_TEST_URL)
const password = process.env.ELDERPULSE_TEST_PASSWORD
assert(['127.0.0.1', 'localhost'].includes(base.hostname) && password)
const timings = {login: [], record: [], stats: []}
const errors = {}
async function request(kind, path, token, body) {
  const started = performance.now()
  try {
    const res = await fetch(new URL('/api' + path, base), {
      method: body ? 'POST' : 'GET', redirect: 'error', signal: AbortSignal.timeout(30000),
      headers: {'Content-Type': 'application/json', ...(token && {Authorization: 'Bearer ' + token})},
      body: JSON.stringify(body)
    })
    if (!res.ok) throw Error('HTTP ' + res.status)
    const payload = await res.json()
    assert.equal(payload.code, 0)
    return payload.data
  } catch (e) {
    const key = kind + ' ' + e.message
    errors[key] = (errors[key] ?? 0) + 1
    throw e
  } finally {
    timings[kind].push(performance.now() - started)
  }
}

function summary(kind) {
  const values = timings[kind].sort((a,b) => a-b)
  return {requests: values.length, p90Ms: Math.round(values[Math.ceil(values.length * .9)-1])}
}

const began = performance.now()
const logins = await Promise.allSettled(Array.from({length: 100}, (_, i) =>
  request('login', '/auth/login', null, {username: 'ep_load_' + i, password})))
console.log(JSON.stringify({login: summary('login'), elapsedMs: Math.round(performance.now()-began), errors}))
const accounts = logins.filter(r => r.status === 'fulfilled').map(r => r.value)
assert.equal(new Set(accounts.map(a => a.userId)).size, 100)
const start = performance.now()
const results = await Promise.allSettled(accounts.map(async ({userId, accessToken}, i) => {
  const path = '/elders/' + userId
  const read = () => request('stats', path + '/stats?metric=SYS_BP&start=2025-05-01&end=2025-05-02', accessToken)
  let written = 0
  assert.equal((await read()).count, 0, '请使用全新样例库')
  for (let step = i; performance.now()-start < 60000; step++) {
    if (step % 4 === 0) {
      const measuredAt = new Date(Date.parse('2025-05-01T00:00:00+08:00') + written*120000).toISOString()
      const row = await request('record', path + '/records', accessToken,
        {metric:'SYS_BP', unit:'mmHg', value:141, measuredAt})
      assert.equal(row.source, 'ELDER')
      written++
    } else {
      const stats = await read()
      assert.equal(stats.count, written)
      if (written) assert.equal(stats.average, 141)
    }
    await pause(500)
  }
  assert.equal((await read()).count, written)
}))
const failed = results.filter(r => r.status === 'rejected')
console.log(JSON.stringify({elapsedMs: Math.round(performance.now()-start), record: summary('record'),
  stats: summary('stats'), failedUsers: failed.length, errors}))
if (failed.length) throw failed[0].reason
