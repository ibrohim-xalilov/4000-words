// Xabar qoidalari: android'dagi NewsDocumentParser va assets/docs/news.md bilan bir xil.

export class PostError extends Error {}

const str = (v) => (typeof v === 'string' ? v.trim() : '')

/** Formadan kelgan qoralamani tekshirib, Firestore maydonlariga aylantiradi. Bo'sh maydonlar tashlab ketiladi. */
export function toFields(draft, { hasNewImage = false, demo = false } = {}) {
  const fields = {}
  const text = typeof draft?.text === 'string' ? draft.text.replace(/\r\n/g, '\n').trim() : ''
  if (text) fields.text = text

  const image = str(draft?.image)
  if (image && !hasNewImage) {
    if (!/^https:\/\/\S+$/.test(image) && !(demo && image.startsWith('data:image/jpeg;'))) throw new PostError("Rasm havolasi https:// bilan boshlanishi kerak")
    fields.image = image
  }

  const telegram = str(draft?.telegram)
  if (telegram) {
    if (!/^https:\/\/t\.me\/(?:c\/)?\w+\/\d+(?:\?\S*)?$/.test(telegram)) {
      throw new PostError("Telegram havolasi post raqami bilan bo'lishi kerak, masalan https://t.me/dictup/245")
    }
    fields.telegram = telegram
  }

  if (draft?.poll) {
    const question = str(draft.poll.question)
    const options = (Array.isArray(draft.poll.options) ? draft.poll.options : []).map(str)
    if (options.some((o) => !o)) throw new PostError("So'rovnomada bo'sh variant bor")
    if (options.length < 2) throw new PostError("So'rovnomada kamida 2 ta variant bo'lishi kerak")
    if (new Set(options).size !== options.length) throw new PostError("So'rovnomada bir xil variantlar bor")
    if (!question) throw new PostError("So'rovnoma savolini yozing")
    fields.poll = { question, options, closed: draft.poll.closed === true }
  }

  if (!fields.text && !fields.poll && !fields.image && !hasNewImage) {
    throw new PostError("Matn, rasm yoki so'rovnomadan kamida bittasi kerak")
  }
  return fields
}

/** Ovozlar variantning tartib raqami bilan saqlanadi: ovoz berilgach tartib o'zgarsa natija buziladi. */
export function checkPollChange(oldPoll, newPoll, totalVotes) {
  if (!oldPoll || !totalVotes) return
  if (!newPoll) throw new PostError("Ovoz berilgan so'rovnomani olib tashlab bo'lmaydi. Uni yakunlang yoki xabarni yashiring")
  const before = oldPoll.options ?? []
  const after = newPoll.options
  if (after.length < before.length) throw new PostError("Ovoz berilgan so'rovnomadan variant o'chirib bo'lmaydi")
  after.forEach((option, i) => {
    const old = before.indexOf(option)
    if (old >= 0 && old !== i) throw new PostError("Ovoz berilgan so'rovnomada variantlar tartibini o'zgartirib bo'lmaydi")
  })
}

/** Ilova oxirgi 30 ta hujjatni o'qiydi (NewsRepository.LIMIT), yashirilgan va o'chirilganlari ham hisobda. */
export const APP_LIMIT = 30

/** Butunlay o'chirilgan xabar o'rnida qolgan bo'sh belgi: `date` va `deleted` dan boshqa hech narsa yo'q. */
export const isTombstone = (doc) => doc.deleted === true && Object.keys(doc).every((k) => ['id', 'date', 'deleted'].includes(k))

/**
 * Keraksiz bo'lib qolgan belgilar. Belgidan yangi kamida 30 ta hujjat bo'lsa, eski nusxasi bor telefon ham
 * uni endi ko'rsatmaydi. @param docs yangisidan eskisiga
 */
export function expiredTombstones(docs) {
  let newer = 0
  return docs.filter((doc) => {
    const expired = newer >= APP_LIMIT && isTombstone(doc)
    if (doc.date instanceof Date) newer++
    return expired
  })
}

export function toPush({ title, body } = {}) {
  const push = { title: str(title), body: str(body) }
  if (!push.title || !push.body) throw new PostError('Bildirishnoma sarlavhasi va matnini yozing')
  if (push.title.length > 80 || push.body.length > 300) throw new PostError('Bildirishnoma juda uzun (sarlavha 80, matn 300 belgigacha)')
  return push
}
