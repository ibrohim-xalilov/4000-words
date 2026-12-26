// Yangiliklarni boshqarish: faqat shu kompyuterda (127.0.0.1) ishlaydi.
import { createServer } from 'node:http'
import { existsSync, readFileSync } from 'node:fs'
import { readFile } from 'node:fs/promises'
import { homedir } from 'node:os'
import { extname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { parseEnv } from 'node:util'
import { exec } from 'node:child_process'
import { FirestoreStore } from './lib/firestore.js'
import { DemoStore, demoUpload } from './lib/demo.js'
import { fcmPusher, googleToken } from './lib/google.js'
import { r2Uploader } from './lib/r2.js'
import { themeCss } from './lib/theme.js'
import { APP_LIMIT, PostError, checkPollChange, expiredTombstones, isTombstone, toFields, toPush } from './lib/post.js'

const HERE = fileURLToPath(new URL('.', import.meta.url))
const REPO = join(HERE, '..')
const APP = join(REPO, 'android/app/src/main')
const PUBLIC_BASE = 'https://pub-6e47b1773dc442dc969c5d51b2cfe125.r2.dev'
export const KEY_PATH = process.env.NEWS_KEY ?? join(homedir(), '.4000-words', 'service-account.json')
const CONTENT_FIELDS = ['text', 'image', 'telegram', 'poll']
const MAX_BODY = 6 * 1024 * 1024
const TYPES = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css' }
const CSP = "default-src 'self'; img-src 'self' https: data: blob:; style-src 'self' 'unsafe-inline'"

async function readJson(req) {
  const chunks = []
  let size = 0
  for await (const chunk of req) {
    size += chunk.length
    if (size > MAX_BODY) throw new PostError('Rasm juda katta')
    chunks.push(chunk)
  }
  try {
    return JSON.parse(Buffer.concat(chunks).toString('utf8'))
  } catch {
    throw new PostError("So'rov noto'g'ri")
  }
}

export function createApp({ store, upload, push, demo = false }) {
  /** Yangi rasm bo'lsa avval u yuklanadi, keyin xabar yoziladi. */
  async function withImage(fields, newImage) {
    if (!newImage) return fields
    if (!upload) throw new PostError("Rasm yuklash sozlanmagan (assets/.env). Rasm havolasini qo'ying")
    const jpeg = Buffer.from(String(newImage), 'base64')
    if (jpeg[0] !== 0xff || jpeg[1] !== 0xd8) throw new PostError('Rasm JPG emas')
    return { ...fields, image: await upload(jpeg) }
  }

  /** Ro'yxat; yo'l-yo'lakay eskirgan bo'sh belgilar tozalanadi. */
  async function listNews() {
    const docs = await store.list()
    for (const { id } of expiredTombstones(docs)) {
      await store.remove(id).catch((error) => console.error("Eski belgi tozalanmadi, keyingi safar qayta uriniladi:", error.message))
    }
    return docs.map((doc, i) => ({ ...doc, old: i >= APP_LIMIT })).filter(({ old, ...doc }) => !isTombstone(doc))
  }

  async function api(req, path) {
    if (req.method === 'GET' && path === '/api/state') {
      return { demo, project: store.projectId, canUpload: !!upload, news: await listNews() }
    }
    if (req.method === 'POST' && path === '/api/news') {
      const { draft, newImage } = await readJson(req)
      const fields = toFields(draft, { hasNewImage: !!newImage, demo })
      return { id: await store.create(await withImage(fields, newImage)) }
    }
    if (req.method === 'POST' && path === '/api/push-test') {
      await push({ ...toPush(await readJson(req)), test: true })
      return {}
    }
    const match = path.match(/^\/api\/news\/([\w-]+)(?:\/(votes|deleted|push))?$/)
    if (!match) return null
    const [, id, action] = match
    const current = await store.get(id)
    if (!current || isTombstone(current)) throw new PostError('Bunday xabar topilmadi')
    const optionCount = current.poll?.options?.length ?? 0

    if (req.method === 'GET' && action === 'votes') return { votes: await store.votes(id, optionCount) }
    if (req.method === 'DELETE' && !action) {
      await store.bury(id, current.date)
      return { id }
    }
    if (req.method === 'POST' && action === 'push') {
      const message = toPush(await readJson(req))
      if (current.deleted) throw new PostError("Yashirilgan xabar haqida bildirishnoma yuborib bo'lmaydi")
      await push({ ...message, id })
      // Ilova bu maydonni o'qimaydi: faqat shu yerda "yuborilgan" deb ko'rsatish uchun
      await store.update(id, { notifiedAt: new Date() }, ['notifiedAt'])
        .catch((error) => console.error("Yuborildi, lekin belgilab bo'lmadi:", error.message))
      return { id }
    }
    if (req.method === 'PUT' && action === 'deleted') {
      const { deleted } = await readJson(req)
      await store.update(id, deleted === true ? { deleted: true } : {}, ['deleted'])
      return { id }
    }
    if (req.method === 'PUT' && !action) {
      const { draft, newImage } = await readJson(req)
      const fields = toFields(draft, { hasNewImage: !!newImage, demo })
      if (optionCount) {
        const votes = await store.votes(id, optionCount)
        checkPollChange(current.poll, fields.poll, votes.reduce((a, b) => a + b, 0))
      }
      await store.update(id, await withImage(fields, newImage), CONTENT_FIELDS)
      return { id }
    }
    return null
  }

  async function asset(path) {
    if (path === '/theme.css') return ['text/css', themeCss(await readFile(join(APP, 'java/uz/alien/dictup/core/designsystem/theme/Color.kt'), 'utf8'))]
    if (path === '/golos.ttf') return ['font/ttf', await readFile(join(APP, 'res/font/golos.ttf'))]
    const name = path === '/' ? 'index.html' : path.slice(1)
    if (!/^[\w-]+\.(html|js|css)$/.test(name) || !existsSync(join(HERE, 'public', name))) return null
    return [TYPES[extname(name)], await readFile(join(HERE, 'public', name))]
  }

  return createServer(async (req, res) => {
    const send = (status, type, body) => {
      res.writeHead(status, {
        'content-type': `${type}; charset=utf-8`, 'cache-control': 'no-store',
        'content-security-policy': CSP, 'x-content-type-options': 'nosniff', 'x-frame-options': 'DENY',
      })
      res.end(body)
    }
    const json = (status, value) => send(status, 'application/json', JSON.stringify(value))
    try {
      // Brauzerdagi begona saytlar bu serverga murojaat qila olmasin (DNS rebinding va CSRF)
      const port = req.socket.localPort
      if (![`127.0.0.1:${port}`, `localhost:${port}`].includes(req.headers.host)) return json(403, { error: 'Ruxsat yo‘q' })
      const { pathname } = new URL(req.url, 'http://localhost')
      if (pathname.startsWith('/api/')) {
        if (req.headers['x-news-admin'] !== '1') return json(403, { error: 'Ruxsat yo‘q' })
        const result = await api(req, pathname)
        return result ? json(200, result) : json(404, { error: 'Topilmadi' })
      }
      const file = req.method === 'GET' ? await asset(pathname) : null
      return file ? send(200, ...file) : json(404, { error: 'Topilmadi' })
    } catch (error) {
      if (!(error instanceof PostError)) console.error(error)
      const offline = error instanceof TypeError && error.message === 'fetch failed'
      const message = offline || error.name === 'TimeoutError' ? "Internetga ulanib bo'lmadi" : error.message
      return json(error instanceof PostError ? 400 : 502, { error: message })
    }
  })
}

function loadEnv(path) {
  return existsSync(path) ? parseEnv(readFileSync(path, 'utf8')) : {}
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const demo = process.argv.includes('--demo') || !existsSync(KEY_PATH)
  const live = () => {
    const key = JSON.parse(readFileSync(KEY_PATH, 'utf8'))
    const token = googleToken(key)
    return {
      store: new FirestoreStore({ token, projectId: key.project_id }),
      upload: r2Uploader(loadEnv(join(REPO, 'assets/.env')), PUBLIC_BASE),
      push: fcmPusher(token, key.project_id),
    }
  }
  const app = createApp(demo ? { demo, store: new DemoStore(), upload: demoUpload, push: async () => {} } : live())
  const port = Number(process.env.PORT ?? 4747)
  app.on('error', (error) => {
    console.error(error.code === 'EADDRINUSE' ? `${port}-port band: dastur allaqachon ochiq bo'lishi mumkin (http://localhost:${port})` : error)
    process.exit(1)
  })
  app.listen(port, '127.0.0.1', () => {
    const url = `http://localhost:${port}`
    console.log(`Yangiliklar: ${url}${demo ? '  (SINOV REJIMI, hech narsa e’lon qilinmaydi)' : ''}`)
    if (demo && !process.argv.includes('--demo')) console.log(`Haqiqiy rejim uchun kalitni shu yerga qo'ying: ${KEY_PATH}`)
    if (process.argv.includes('--open') && process.platform === 'win32') exec(`start "" ${url}`)
  })
}
