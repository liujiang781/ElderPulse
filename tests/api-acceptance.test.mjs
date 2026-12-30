import assert from 'node:assert/strict'
import { test } from 'node:test'

const base = process.env.ELDERPULSE_TEST_URL
const demo = process.env.ELDERPULSE_TEST_MODE === 'demo'
const business = process.env.ELDERPULSE_TEST_MODE === 'business'
const password = process.env.ELDERPULSE_TEST_PASSWORD
const json = { 'Content-Type': 'application/json' }
const validRoles = {
  admin: 'ADMIN', doc_zhang: 'DOCTOR', doc_li: 'DOCTOR',
  elder_wang: 'ELDER', family_chen: 'FAMILY',
}

if (!base || (!demo && !business) || (business && !password)) {
  throw new Error('请配置 ELDERPULSE_TEST_URL、ELDERPULSE_TEST_MODE=demo 或 business。business 还需 ELDERPULSE_TEST_PASSWORD。')
}

async function request(path, { method = 'GET', token, body, status = 200 } = {}) {
  const response = await fetch(new URL(path, base), {
    method,
    headers: { ...json, ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
    redirect: 'error',
    signal: AbortSignal.timeout(5000),
  })
  assert.equal(response.status, status, `${method} ${path} HTTP 状态`)
  const payload = await response.json()
  assert.equal(payload.code, status < 300 ? 0 : status, `${method} ${path} 业务码`)
  return payload.data
}

if (demo) {
  test('D01 演示数据包含三个人工来源', async () => {
    const data = await request('/api/demo/records')
    assert.deepEqual(data.map(({ source, heartRate }) => [source, heartRate]), [
      ['ELDER', 72], ['FAMILY', 81], ['DOCTOR', 75],
    ])
  })

  const range = { lower: 90, upper: 140 }
  const cases = [
    ['P01 非法值被拦截', 0, range, null, null, 400],
    ['P02 无个人和默认阈值', 100, null, null, 'UNASSESSED', 200],
    ['P03 刚低于下限', 89.99, range, null, 'LOW', 200],
    ['P04 等于下限', 90, range, null, 'NORMAL', 200],
    ['P04 等于上限', 140, range, null, 'NORMAL', 200],
    ['P04 上下限相等', 100, { lower: 100, upper: 100 }, null, 'NORMAL', 200],
    ['P05 区间内', 100, range, null, 'NORMAL', 200],
    ['P06 刚高于上限', 140.01, range, null, 'HIGH', 200],
    ['P07 默认阈值', 140.01, null, range, 'HIGH', 200],
    ['P08 个人阈值优先', 140.01, { lower: 90, upper: 150 }, range, 'NORMAL', 200],
  ]
  for (const [name, value, personal, fallback, alert, status] of cases) {
    test(name, async () => {
      const current = {
        elderId: 3, metric: 'SYSTOLIC', value,
        measuredAt: '2026-01-01T08:00:00+08:00', source: 'ELDER',
      }
      const data = await request('/api/demo/preview', {
        method: 'POST', body: { current, recent: [], personal, fallback }, status,
      })
      if (status === 200) assert.deepEqual(data, { unit: 'mmHg', alert, match: 'NEW' })
    })
  }
}

if (business) {
  async function login(username, status = 200) {
    return request('/api/auth/login', { method: 'POST', body: { username, password }, status })
  }

  test('F08/F09 按老人列出可选联系人，未授权时拒绝访问', async () => {
    const path = '/api/elders/3/contacts'
    await request(path, { status: 401 })
    for (const [username, expected] of [
      ['admin', null], ['doc_li', null],
      ['doc_zhang', [['3', 'ELDER'], ['5', 'FAMILY']]],
      ['elder_wang', [['1', 'DOCTOR']]], ['family_chen', [['1', 'DOCTOR']]],
    ]) {
      const { accessToken: token } = await login(username)
      try {
        const contacts = await request(path, { token, status: expected ? 200 : 403 })
        if (expected) {
          assert.deepEqual(contacts.map(c => [c.userId, c.role]), expected)
          for (const c of contacts) {
            assert.ok(c.displayName.trim())
            assert.deepEqual(Object.keys(c).sort(), ['displayName', 'role', 'userId'])
          }
        }
      } finally {
        await request('/api/auth/logout', { method: 'POST', token })
      }
    }
  })

  test('F01 四角色登录、当前身份及停用账号', async () => {
    for (const [username, role] of Object.entries(validRoles)) {
      const session = await login(username)
      assert.equal(session.role, role)
      assert.ok(session.accessToken)
      const me = await request('/api/auth/me', { token: session.accessToken })
      assert.equal(me.userId, session.userId)
      assert.equal(me.role, role)
    }
    await login('disabled_demo', 401)
  })

  test('F02、F04 档案访问受会话、归属和医患分配约束', async () => {
    const archive = '/api/elders/3/archive'
    await request(archive, { status: 401 })
    for (const username of ['doc_zhang', 'elder_wang']) {
      const { accessToken } = await login(username)
      await request(archive, { token: accessToken })
    }
    const { accessToken } = await login('doc_li')
    await request(archive, { token: accessToken, status: 403 })
  })

  if (process.env.ELDERPULSE_TEST_WRITE === 'true') test('F03 管理员编辑和撤下公告后，老人列表同步更新', async () => {
    const { accessToken: admin } = await login('admin')
    const { accessToken: elder } = await login('elder_wang')
    const title = '公告验收-' + Date.now()
    const body = { title, content: '演示公告' }
    const list = async () => (await request('/api/notices', { token: elder })).items
    const { noticeId } = await request('/api/notices', { method: 'POST', token: admin, body })
    const path = '/api/notices/' + noticeId
    try {
      assert.ok((await list()).some(item => item.title === title))
      await request(path, { method: 'PUT', token: elder, body, status: 403 })
      await request(path, { method: 'DELETE', token: elder, status: 403 })
      await request(path, { method: 'PUT', token: admin, body: { ...body, title: title + '修订' } })
      assert.ok((await list()).some(item => item.title === title + '修订'))
    } finally {
      await request(path, { method: 'DELETE', token: admin })
    }
    assert.ok((await list()).every(item => !item.title.startsWith(title)))
  })
  test('F03 普通用户只能看到已发布公告', async () => {
    const { accessToken } = await login('elder_wang')
    const { items } = await request('/api/notices', { token: accessToken })
    assert.ok(items.some(({ title }) => title === '冬季血压管理小知识'))
    assert.ok(items.every(({ title }) => title !== '系统维护通知（已撤下）'))
  })

  test('F07 统计范围、精度、空集和家庭关系失效', async () => {
    const { accessToken } = await login('doc_zhang')
    const path = '/api/elders/3/stats'
    const query = (startDay, endDay) => new URLSearchParams({
      metric: 'SYS_BP',
      start: `2026-12-${startDay}T00:00:00+08:00`, end: `2026-12-${endDay}T00:00:00+08:00`,
    })
    for (const [start, end, count, average, abnormalCount] of [
      [20, 26, 6, 126.83, 2], [23, 25, 2, 113, 2], [26, 27, 0, null, 0],
    ]) {
      const data = await request(`${path}?${query(start, end)}`, { token: accessToken })
      assert.equal(data.count, count)
      assert.equal(data.average, average)
      assert.equal(data.abnormalCount, abnormalCount)
      assert.equal(data.points.length, count)
    }
    const family = await login('family_chen')
    await request(`/api/elders/4/stats?${query(20, 26)}`, { token: family.accessToken, status: 403 })
  })
}
