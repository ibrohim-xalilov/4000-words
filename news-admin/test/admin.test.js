import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { createApp } from '../server.js'
import { DemoStore, demoUpload } from '../lib/demo.js'
import { FirestoreStore } from '../lib/firestore.js'
import { pushMessage } from '../lib/google.js'
import { checkPollChange, expiredTombstones, toFields } from '../lib/post.js'
import { themeCss } from '../lib/theme.js'

const poll = (options, closed = false) => ({ question: 'Savol?', options, closed })

test('qoralama tekshiruvi', () => {
  assert.deepEqual(toFields({ text: ' a\r\nb ', image: '', telegram: '', poll: null }), { text: 'a\nb' })
  assert.throws(() => toFields({ text: '  ' }), /kamida bittasi/)
  assert.throws(() => toFields({ text: 'a', image: 'http://x/a.jpg' }), /https/)
  assert.throws(() => toFields({ text: 'a', telegram: 'https://t.me/dictup' }), /post raqami/)
  assert.throws(() => toFields({ poll: poll(['bir']) }), /kamida 2/)
  assert.throws(() => toFields({ poll: poll(['bir', ' ']) }), /bo'sh variant/)
  assert.deepEqual(toFields({ poll: poll(['bir', 'ikki']) }), { poll: poll(['bir', 'ikki']) })
})

test("ovoz berilgan so'rovnoma tartibi himoyalangan", () => {
  const old = poll(['a', 'b'])
  assert.doesNotThrow(() => checkPollChange(old, poll(['b', 'a']), 0))
  assert.doesNotThrow(() => checkPollChange(old, poll(['a!', 'b', 'c']), 5))
  assert.throws(() => checkPollChange(old, poll(['b', 'a']), 5), /tartibini/)
  assert.throws(() => checkPollChange(old, poll(['c', 'a', 'b']), 5), /tartibini/)
  assert.throws(() => checkPollChange(old, undefined, 5), /olib tashlab/)
})

test("faqat bo'sh va eskirgan belgilar tozalanadi", () => {
  const docs = (n) => Array.from({ length: n }, (_, i) => ({ id: `p${i}`, date: new Date(1e12 - i), text: 'a' }))
  const mark = { id: 'belgi', date: new Date(1), deleted: true }
  const hidden = { id: 'yashirin', date: new Date(0), deleted: true, text: 'matn' }
  assert.deepEqual(expiredTombstones([...docs(29), mark]), [])
  assert.deepEqual(expiredTombstones([...docs(30), mark, hidden]), [mark])
  // Sanasi noto'g'ri hujjat ilovada hisobga kirmaydi
  assert.deepEqual(expiredTombstones([{ id: 'x', date: '2026', text: 'a' }, ...docs(29), mark]), [])
})

test('sinov bildirishnomasi foydalanuvchilar mavzusiga bormaydi, nomlar ilovadagi bilan bir xil', () => {
  const gradle = readFileSync(new URL('../../android/app/build.gradle.kts', import.meta.url), 'utf8')
  const release = gradle.split('        release {')[1].split('create("staging")')[0]
  const live = pushMessage({ title: 'a', body: 'b', id: 'x' }).message
  const trial = pushMessage({ title: 'a', body: 'b', test: true }).message
  assert.ok(release.includes(`"NEWS_TOPIC", "\\"${live.topic}\\""`))
  assert.ok(gradle.split('buildTypes')[0].includes(`"NEWS_TOPIC", "\\"${trial.topic}\\""`))
  assert.notEqual(live.topic, trial.topic)
})

test('ranglar ilovadagi Color.kt dan olinadi', () => {
  const css = themeCss(readFileSync(new URL('../../android/app/src/main/java/uz/alien/dictup/core/designsystem/theme/Color.kt', import.meta.url), 'utf8'))
  const [light, dark] = css.trim().split('\n')
  for (const part of [light, dark]) {
    for (const key of ['mainBackground', 'cardBackground', 'primary', 'primaryText', 'secondaryText', 'textNoBackground', 'newsChip', 'newsPollFill', 'newsPollOption', 'newsDivider']) {
      assert.match(part, new RegExp(`--${key}:#[0-9A-F]{8};`, 'i'))
    }
  }
})

async function scenario(t, store) {
  const sent = []
  const server = createApp({ store, upload: demoUpload, demo: true, push: async (p) => { sent.push(p) } })
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve))
  t.after(() => server.close())
  const base = `http://127.0.0.1:${server.address().port}`
  const call = async (path, method = 'GET', body, headers = { 'x-news-admin': '1' }) => {
    const res = await fetch(`${base}/api/${path}`, { method, headers, body: body && JSON.stringify(body) })
    return { status: res.status, ...(await res.json()) }
  }
  const find = async (id) => (await call('state')).news.find((p) => p.id === id)

  assert.equal((await call('state', 'GET', undefined, {})).status, 403)
  assert.equal((await fetch(`${base}/..%2fserver.js`)).status, 404)
  assert.equal((await call('news', 'POST', { draft: { text: '' } })).status, 400)

  const started = Date.now()
  const { id } = await call('news', 'POST', { draft: { text: "O'zbekcha 🎉", telegram: 'https://t.me/dictup/1', poll: poll(['a', 'b']) } })
  let post = await find(id)
  assert.equal(post.text, "O'zbekcha 🎉")
  assert.deepEqual(post.poll, poll(['a', 'b']))
  assert.ok(Math.abs(new Date(post.date) - started) < 60_000)
  assert.deepEqual((await call(`news/${id}/votes`)).votes, [0, 0])

  const date = post.date
  await call(`news/${id}`, 'PUT', { draft: { text: 'yangi', poll: poll(['a', 'b', 'c'], true) } })
  post = await find(id)
  assert.deepEqual([post.text, post.telegram, post.date, post.poll.options.length, post.poll.closed], ['yangi', undefined, date, 3, true])

  assert.equal((await call(`news/${id}/push`, 'POST', { title: 'a', body: ' ' })).status, 400)
  assert.equal((await call('push-test', 'POST', { title: 'a', body: 'b' })).status, 200)
  assert.equal((await find(id)).notifiedAt, undefined)
  assert.equal((await call(`news/${id}/push`, 'POST', { title: 'a', body: 'b' })).status, 200)
  assert.ok((await find(id)).notifiedAt)
  assert.deepEqual(sent, [{ title: 'a', body: 'b', test: true }, { title: 'a', body: 'b', id }])

  await call(`news/${id}/deleted`, 'PUT', { deleted: true })
  assert.equal((await call(`news/${id}/push`, 'POST', { title: 'a', body: 'b' })).status, 400)
  assert.equal((await find(id)).deleted, true)
  assert.equal((await find(id)).text, 'yangi')
  await call(`news/${id}/deleted`, 'PUT', { deleted: false })
  assert.equal((await find(id)).deleted, undefined)
  assert.equal((await call('news/yoq', 'PUT', { draft: { text: 'a' } })).status, 400)
  return { id, call }
}

/** O'chirish: avval belgi qoladi, 30 ta yangi xabardan keyin hujjatning o'zi ham yo'qoladi. */
async function removal({ id, call }, store) {
  const { date } = await store.get(id)
  assert.equal((await call(`news/${id}`, 'DELETE')).status, 200)
  assert.deepEqual(await store.get(id), { id, date, deleted: true })
  assert.equal((await call('state')).news.some((p) => p.id === id), false)
  assert.equal((await call(`news/${id}`, 'PUT', { draft: { text: 'a' } })).status, 400)
  assert.deepEqual(await store.get(id), { id, date, deleted: true })
  const keep = (await call('news', 'POST', { draft: { text: 'yashirin' } })).id
  await call(`news/${keep}/deleted`, 'PUT', { deleted: true })
  await new Promise((resolve) => setTimeout(resolve, 5))
  for (let i = 0; i < 30; i++) await call('news', 'POST', { draft: { text: `x${i}` } })
  const { news } = await call('state')
  assert.equal(await store.get(id), null)
  assert.equal((await store.get(keep)).text, 'yashirin')
  assert.equal(news.find((p) => p.id === keep).old, true)
  assert.equal(news.filter((p) => !p.old).length, 30)
}

test('sinov rejimi: yaratish, tahrirlash, yashirish', async (t) => {
  const store = new DemoStore()
  const { id, call } = await scenario(t, store)
  const swapped = await call('news/namuna-2', 'PUT', { draft: { poll: poll(['Iboralar', "Fe'llar", "IELTS so'zlari"]) } })
  assert.equal(swapped.status, 400)
  const image = await call('news', 'POST', { draft: {}, newImage: Buffer.from([0xff, 0xd8, 0xff]).toString('base64') })
  assert.equal(image.status, 200)
  await removal({ id, call }, store)
})

// Ishga tushirish: firebase emulators:exec --only firestore "npm test"
test('Firestore emulyatori', { skip: !process.env.FIRESTORE_EMULATOR_HOST }, async (t) => {
  const emulator = process.env.FIRESTORE_EMULATOR_HOST
  const store = new FirestoreStore({ projectId: 'demo-news', emulator })
  const { id, call } = await scenario(t, store)
  for (const [uid, option] of [['u1', '1'], ['u2', '1'], ['u3', '0']]) {
    const res = await fetch(`http://${emulator}/v1/${store.root}/news/${id}/votes?documentId=${uid}`, {
      method: 'POST', headers: { authorization: 'Bearer owner', 'content-type': 'application/json' },
      body: JSON.stringify({ fields: { option: { integerValue: option } } }),
    })
    assert.ok(res.ok)
  }
  assert.deepEqual((await call(`news/${id}/votes`)).votes, [1, 2, 0])
  assert.equal((await call(`news/${id}`, 'PUT', { draft: { poll: poll(['b', 'a', 'c']) } })).status, 400)
  await store.bury(id, (await store.get(id)).date)
  assert.deepEqual(await store.votes(id, 3), [0, 0, 0])
  await store.update(id, { text: 'yana' }, ['text'])
  await removal({ id, call }, store)
})
