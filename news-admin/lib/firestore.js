// Firestore REST API, xizmat hisobi (service account) kaliti bilan.
import { randomBytes } from 'node:crypto'

export function encode(v) {
  if (v === null || v === undefined) return { nullValue: null }
  if (typeof v === 'string') return { stringValue: v }
  if (typeof v === 'boolean') return { booleanValue: v }
  if (typeof v === 'number') return Number.isInteger(v) ? { integerValue: String(v) } : { doubleValue: v }
  if (v instanceof Date) return { timestampValue: v.toISOString() }
  if (Array.isArray(v)) return { arrayValue: { values: v.map(encode) } }
  return { mapValue: { fields: encodeFields(v) } }
}
export const encodeFields = (o) => Object.fromEntries(Object.entries(o).map(([k, v]) => [k, encode(v)]))

export function decode(v) {
  if ('timestampValue' in v) return new Date(v.timestampValue)
  if ('integerValue' in v) return Number(v.integerValue)
  if ('arrayValue' in v) return (v.arrayValue.values ?? []).map(decode)
  if ('mapValue' in v) return decodeFields(v.mapValue.fields)
  return Object.values(v)[0]
}
export const decodeFields = (f = {}) => Object.fromEntries(Object.entries(f).map(([k, v]) => [k, decode(v)]))

export class FirestoreStore {
  /** @param token kirish tokenini beradigan funksiya; @param emulator "127.0.0.1:8085" (faqat testlar uchun) */
  constructor({ token, projectId, emulator }) {
    this.token = emulator ? async () => 'owner' : token
    this.projectId = projectId
    this.root = `projects/${projectId}/databases/(default)/documents`
    this.base = `${emulator ? `http://${emulator}` : 'https://firestore.googleapis.com'}/v1/`
  }

  async #call(path, body, method = 'POST') {
    const res = await fetch(this.base + path, {
      method,
      headers: { authorization: `Bearer ${await this.token()}`, 'content-type': 'application/json' },
      body: JSON.stringify(body),
      signal: AbortSignal.timeout(20_000),
    })
    const json = await res.json()
    if (!res.ok) {
      const error = (Array.isArray(json) ? json[0] : json).error
      throw new Error(`Firestore: ${error?.message ?? res.status}`)
    }
    return json
  }

  #doc(document) {
    return { id: document.name.split('/').pop(), ...decodeFields(document.fields) }
  }

  /** Yangisidan eskisiga. Ilova oxirgi 30 tasini ko'rsatadi. */
  async list(limit = 60) {
    const rows = await this.#call(`${this.root}:runQuery`, {
      structuredQuery: {
        from: [{ collectionId: 'news' }],
        orderBy: [{ field: { fieldPath: 'date' }, direction: 'DESCENDING' }],
        limit,
      },
    })
    return rows.filter((r) => r.document).map((r) => this.#doc(r.document))
  }

  async get(id) {
    const rows = await this.#call(`${this.root}:batchGet`, { documents: [`${this.root}/news/${id}`] })
    return rows[0]?.found ? this.#doc(rows[0].found) : null
  }

  /** Sanani server qo'yadi: kompyuter soati noto'g'ri bo'lsa ham xabar o'z vaqti bilan chiqadi. */
  async create(fields) {
    const id = randomBytes(15).toString('base64url').replace(/[-_]/g, 'x')
    await this.#call(`${this.root}:commit`, {
      writes: [{
        update: { name: `${this.root}/news/${id}`, fields: encodeFields(fields) },
        updateTransforms: [{ fieldPath: 'date', setToServerValue: 'REQUEST_TIME' }],
        currentDocument: { exists: false },
      }],
    })
    return id
  }

  /** Faqat [mask] dagi maydonlar o'zgaradi; `fields` da yo'q bo'lgani o'chiriladi. */
  async update(id, fields, mask) {
    await this.#call(`${this.root}:commit`, {
      writes: [{
        update: { name: `${this.root}/news/${id}`, fields: encodeFields(fields) },
        updateMask: { fieldPaths: mask },
        currentDocument: { exists: true },
      }],
    })
  }

  /** Mazmunini o'chirib, o'rnida ilova tushunadigan bo'sh belgi qoldiradi. */
  async bury(id, date) {
    await this.#call(`${this.root}:commit`, {
      writes: [{
        update: { name: `${this.root}/news/${id}`, fields: encodeFields({ date, deleted: true }) },
        currentDocument: { exists: true },
      }],
    })
    await this.#deleteVotes(id)
  }

  /** Hujjatni o'zini ham o'chiradi. Ovozlar avval: hujjatsiz qolib ketmasin. */
  async remove(id) {
    await this.#deleteVotes(id)
    await this.#call(`${this.root}:commit`, { writes: [{ delete: `${this.root}/news/${id}` }] })
  }

  async #deleteVotes(id) {
    const page = 300
    while (true) {
      const rows = await this.#call(`${this.root}/news/${id}:runQuery`, {
        structuredQuery: { select: { fields: [{ fieldPath: '__name__' }] }, from: [{ collectionId: 'votes' }], limit: page },
      })
      const names = rows.filter((r) => r.document).map((r) => r.document.name)
      if (names.length) await this.#call(`${this.root}:commit`, { writes: names.map((name) => ({ delete: name })) })
      if (names.length < page) return
    }
  }

  async votes(id, optionCount) {
    return Promise.all(Array.from({ length: optionCount }, async (_, option) => {
      const rows = await this.#call(`${this.root}/news/${id}:runAggregationQuery`, {
        structuredAggregationQuery: {
          structuredQuery: {
            from: [{ collectionId: 'votes' }],
            where: { fieldFilter: { field: { fieldPath: 'option' }, op: 'EQUAL', value: encode(option) } },
          },
          aggregations: [{ alias: 'n', count: {} }],
        },
      })
      return Number(rows[0]?.result?.aggregateFields?.n?.integerValue ?? 0)
    }))
  }
}
