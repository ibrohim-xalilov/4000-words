// Google'ga xizmat hisobi (service account) kaliti bilan kirish va bildirishnoma yuborish.
import { createSign } from 'node:crypto'

const SCOPE = 'https://www.googleapis.com/auth/datastore https://www.googleapis.com/auth/firebase.messaging'
const b64 = (v) => Buffer.from(v).toString('base64url')

/** @return muddati tugaguncha eslab qolinadigan token funksiyasi */
export function googleToken(key) {
  let cached = null
  return async () => {
    const now = Math.floor(Date.now() / 1000)
    if (cached && cached.until > now) return cached.value
    const head = `${b64('{"alg":"RS256","typ":"JWT"}')}.${b64(JSON.stringify({
      iss: key.client_email, scope: SCOPE, aud: 'https://oauth2.googleapis.com/token', iat: now, exp: now + 3600,
    }))}`
    const assertion = `${head}.${createSign('RSA-SHA256').update(head).sign(key.private_key, 'base64url')}`
    const res = await fetch('https://oauth2.googleapis.com/token', {
      method: 'POST',
      body: new URLSearchParams({ grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer', assertion }),
      signal: AbortSignal.timeout(20_000),
    })
    const body = await res.json()
    if (!res.ok) throw new Error(`Google kalitni qabul qilmadi: ${body.error_description ?? body.error}`)
    cached = { value: body.access_token, until: now + body.expires_in - 120 }
    return cached.value
  }
}

/** FCM xabari. Mavzular NewsNotifications.kt bilan bir xil: `news` foydalanuvchilar, `news_test` Debug va Perf. */
export const pushMessage = ({ title, body, id, test }) => ({
  message: {
    topic: test ? 'news_test' : 'news',
    notification: { title, body },
    data: { open: 'news' },
    android: {
      ttl: '259200s', // telefon 3 kun ichida internetga chiqmasa, eskirgan xabar bormaydi
      notification: { channel_id: 'news', tag: id ?? 'test' }, // qayta yuborilsa ustma-ust chiqmaydi, almashadi
    },
  },
})

export function fcmPusher(token, projectId) {
  return async (push) => {
    const res = await fetch(`https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`, {
      method: 'POST',
      headers: { authorization: `Bearer ${await token()}`, 'content-type': 'application/json' },
      body: JSON.stringify(pushMessage(push)),
      signal: AbortSignal.timeout(20_000),
    })
    if (!res.ok) throw new Error(`Bildirishnoma yuborilmadi: ${(await res.json()).error?.message ?? res.status}`)
  }
}
