// Rasmni Cloudflare R2'ga yuklash (S3 PUT, AWS Signature V4).
import { createHash, createHmac, randomBytes } from 'node:crypto'

const sha = (v) => createHash('sha256').update(v).digest('hex')
const hmac = (key, v) => createHmac('sha256', key).update(v).digest()

export function signPut({ url, body, accessKeyId, secret, region = 'auto', now = new Date() }) {
  const { host, pathname } = new URL(url)
  const time = now.toISOString().replace(/[-:]|\.\d{3}/g, '')
  const day = time.slice(0, 8)
  const hash = sha(body)
  const signed = 'host;x-amz-content-sha256;x-amz-date'
  const request = `PUT\n${pathname}\n\nhost:${host}\nx-amz-content-sha256:${hash}\nx-amz-date:${time}\n\n${signed}\n${hash}`
  const scope = `${day}/${region}/s3/aws4_request`
  const key = [day, region, 's3', 'aws4_request'].reduce(hmac, `AWS4${secret}`)
  const signature = hmac(key, `AWS4-HMAC-SHA256\n${time}\n${scope}\n${sha(request)}`).toString('hex')
  return {
    'x-amz-content-sha256': hash,
    'x-amz-date': time,
    authorization: `AWS4-HMAC-SHA256 Credential=${accessKeyId}/${scope}, SignedHeaders=${signed}, Signature=${signature}`,
  }
}

export function r2Uploader(env, publicBase) {
  const { R2_ENDPOINT, R2_BUCKET, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY } = env
  if (!R2_ENDPOINT || !R2_BUCKET || !R2_ACCESS_KEY_ID || !R2_SECRET_ACCESS_KEY) return null
  return async (jpeg) => {
    const name = `news/${new Date().toISOString().slice(0, 10)}-${randomBytes(4).toString('hex')}.jpg`
    const url = `${R2_ENDPOINT.replace(/\/+$/, '')}/${R2_BUCKET}/${name}`
    const res = await fetch(url, {
      method: 'PUT',
      headers: {
        ...signPut({ url, body: jpeg, accessKeyId: R2_ACCESS_KEY_ID, secret: R2_SECRET_ACCESS_KEY }),
        'content-type': 'image/jpeg',
        'cache-control': 'public, max-age=31536000, immutable',
      },
      body: jpeg,
      signal: AbortSignal.timeout(60_000),
    })
    if (!res.ok) throw new Error(`Rasm R2'ga yuklanmadi (${res.status})`)
    return `${publicBase}/${name}`
  }
}
