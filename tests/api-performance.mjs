import assert from 'node:assert/strict'
import { performance } from 'node:perf_hooks'

// 每轮会写入固定时间段的虚构测量。使用新导入的隔离样例库。
const base = new URL(process.env.ELDERPULSE_TEST_URL)
const password = process.env.ELDERPULSE_TEST_PASSWORD
assert.ok(['127.0.0.1', 'localhost'].includes(base.hostname), '请使用本机隔离演示服务')
assert.ok(password, '请设置 ELDERPULSE_TEST_PASSWORD')

const elder = '/api/elders/3'
const start = Date.parse('2025-03-01T00:00:00+08:00')
const requestsPerWorker = 4
let token
let sequence = 0

async function request(path, body) {
  const response = await fetch(new URL(path, base), {
    method: body === undefined ? 'GET' : 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(15000),
  })
  assert.equal(response.status, 200)
  const payload = await response.json()
  assert.equal(payload.code, 0)
  return payload.data
}

const stats = (metric, startAt, endAt) =>
  request(`${elder}/stats?${new URLSearchParams({ metric, start: startAt, end: endAt })}`)

const scenarios = [
  ['archive', async () => {
    const data = await request(`${elder}/archive`)
    assert.ok('bloodType' in data)
  }],
  ['stats', async () => {
    const data = await stats('SYS_BP', '2026-12-20', '2026-12-26')
    assert.equal(data.count, 6)
    assert.equal(data.average, 126.83)
    assert.equal(data.abnormalCount, 2)
  }],
  ['record', async () => {
    // 相邻输入间隔两分钟，避免命中一分钟内的重复确认逻辑。
    const measuredAt = new Date(start + sequence++ * 120000).toISOString()
    const data = await request(`${elder}/records`, {
      metric: 'SYS_BP', value: 141, unit: 'mmHg', measuredAt,
    })
    assert.equal(data.source, 'DOCTOR')
    assert.equal(data.abnormal, true)
  }],
]

async function run(name, action, concurrency) {
  const latencies = []
  const errors = {}
  const began = performance.now()
  const workers = Array.from({ length: concurrency }, async () => {
    for (let i = 0; i < requestsPerWorker; i++) {
      const sent = performance.now()
      try {
        await action()
      } catch (error) {
        errors[error.message] = (errors[error.message] ?? 0) + 1
      } finally {
        latencies.push(performance.now() - sent)
      }
    }
  })
  await Promise.all(workers)
  const elapsed = performance.now() - began
  latencies.sort((a, b) => a - b)
  const requests = latencies.length
  const failures = Object.values(errors).reduce((sum, count) => sum + count, 0)
  console.log(JSON.stringify({
    endpoint: name,
    concurrency,
    requests,
    failures,
    meanMs: Math.round(latencies.reduce((sum, ms) => sum + ms, 0) / requests),
    p90Ms: Math.round(latencies[Math.ceil(requests * 0.9) - 1]),
    maxMs: Math.round(latencies.at(-1)),
    successfulRequestsPerSecond: Number(((requests - failures) * 1000 / elapsed).toFixed(1)),
    errors,
  }))
  return failures
}

token = (await request('/api/auth/login', { username: 'doc_zhang', password })).accessToken
assert.ok(token)

const existing = await stats('SYS_BP', '2025-03-01', '2025-03-03')
assert.equal(existing.count, 0, '复测时请换用干净样例库')

for (const [, action] of scenarios) {
  for (let i = 0; i < 5; i++) await action()
}

let failures = 0
let failedWrites = 0
for (const concurrency of [50, 100]) {
  for (const [name, action] of scenarios) {
    const failed = await run(name, action, concurrency)
    failures += failed
    if (name === 'record') failedWrites += failed
  }
}

const written = await stats('SYS_BP', '2025-03-01', '2025-03-03')
assert.equal(written.count, sequence - failedWrites, '隔离时段写入条数与测试结果不一致')
assert.equal(written.abnormalCount, written.count)
console.log(JSON.stringify({ verifiedRecords: written.count, verifiedAbnormal: written.abnormalCount }))
process.exitCode = failures === 0 ? 0 : 1
