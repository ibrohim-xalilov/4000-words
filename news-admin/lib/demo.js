// Sinov rejimi: hammasi xotirada, internetga hech narsa chiqmaydi.
import { randomUUID } from 'node:crypto'

const ago = (hours) => new Date(Date.now() - hours * 3600_000)

export class DemoStore {
  projectId = 'sinov'
  docs = new Map([
    ['namuna-1', {
      date: ago(50), telegram: 'https://t.me/dictup/245',
      text: "**Yangi versiya chiqdi!** 🎉\n\nNimalar o'zgardi:\n- Testda yangi ball tizimi\n- So'zlarni yodlashda yangi effekt\n\nBatafsil: [kanalimizda](https://t.me/dictup)",
    }],
    ['namuna-2', {
      date: ago(3), text: 'Fikringiz biz uchun muhim 👇',
      poll: { question: "Keyingi qaysi bo'limni qo'shaylik?", options: ["Fe'llar", 'Iboralar', "IELTS so'zlari"], closed: false },
    }],
  ])
  demoVotes = { 'namuna-2': [12, 7, 21] }

  #copy = (id) => ({ id, ...structuredClone(this.docs.get(id)) })
  async list() { return [...this.docs.keys()].map(this.#copy).sort((a, b) => b.date - a.date) }
  async get(id) { return this.docs.has(id) ? this.#copy(id) : null }
  async create(fields) {
    const id = randomUUID()
    this.docs.set(id, { ...fields, date: new Date() })
    return id
  }
  async update(id, fields, mask) {
    const doc = this.docs.get(id)
    for (const key of mask) {
      if (key in fields) doc[key] = fields[key]
      else delete doc[key]
    }
  }
  async bury(id, date) { this.docs.set(id, { date, deleted: true }) }
  async remove(id) { this.docs.delete(id) }
  async votes(id, n) { return Array.from({ length: n }, (_, i) => this.demoVotes[id]?.[i] ?? 0) }
}

export const demoUpload = async (jpeg) => `data:image/jpeg;base64,${jpeg.toString('base64')}`
