// android'dagi NewsMarkdown.kt ning aynan nusxasi, faqat natija HTML. Biri o'zgarsa ikkinchisini ham o'zgartiring.

const HEADING = /^ {0,3}(#{1,6})\s+(.*?)\s*#*$/
const BULLET = /^(\s*)[-*+]\s+(.*)$/
const ORDERED = /^(\s*)(\d{1,9})[.)]\s+(.*)$/
const QUOTE = /^\s{0,3}>\s?(.*)$/
const LINK = /\[([^\]]+)]\(\s*(\S+?)\s*\)/y
const AUTOLINK = /<(https?:\/\/[^\s>]+)>/y
const BARE_URL = /https?:\/\/[^\s<>()[\]]+/y
const TRAILING = /[.,:;!?"']+$/
const ESCAPABLE = '\\`*_{}[]()#+-.!~>|'
const HEADING_SIZES = [2, 1.5, 1.17, 1, 0.83, 0.67]
const EMPHASIS = [['**', 'b'], ['__', 'b'], ['~~', 's'], ['*', 'i'], ['_', 'i']]

const isWord = (c) => c !== undefined && /[\p{L}\p{Nd}]/u.test(c)
const isSpace = (c) => /\s/.test(c)
export const escapeHtml = (s) => s.replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`)

function matchAt(regex, text, at) {
  regex.lastIndex = at
  return regex.exec(text)
}

const anchor = (url, html) => (/^(https?|tg|mailto):/i.test(url)
  ? `<a href="${escapeHtml(url)}" target="_blank" rel="noreferrer">${html}</a>`
  : `<a>${html}</a>`)

export function toHtml(markdown) {
  return blocks(markdown.replace(/\r\n/g, '\n'))
    .map((block) => `<div class="md-block">${block.map((l) => `<div class="md-line">${line(l)}</div>`).join('')}</div>`)
    .join('')
}

/** Bo'sh qatorlar bilan ajratilgan bloklar; ``` ichidagi bo'sh qatorlar blokni bo'lmaydi. */
export function blocks(text) {
  const result = []
  let current = []
  let inFence = false
  for (const raw of text.split('\n')) {
    if (raw.trimStart().startsWith('```')) {
      inFence = !inFence
    } else if (inFence) {
      current.push({ code: raw })
    } else if (!raw.trim()) {
      if (current.length) result.push(current)
      current = []
    } else {
      current.push({ text: raw.trimEnd() })
    }
  }
  if (current.length) result.push(current)
  return result
}

function line({ code, text }) {
  if (code !== undefined) return code ? `<code>${escapeHtml(code)}</code>` : '<br>'
  let m
  if ((m = HEADING.exec(text))) return `<b style="font-size:${HEADING_SIZES[m[1].length - 1]}em">${inline(m[2])}</b>`
  if ((m = BULLET.exec(text))) return `${m[1].replace(/\t/g, '  ')}•  ${inline(m[2])}`
  if ((m = ORDERED.exec(text))) return `${m[1]}${m[2]}. ${inline(m[3])}`
  if ((m = QUOTE.exec(text))) return `<i class="md-quote">${inline(m[1])}</i>`
  return inline(text)
}

function inline(text) {
  let out = ''
  let i = 0
  while (i < text.length) {
    const c = text[i]
    if (c === '\\' && i + 1 < text.length && ESCAPABLE.includes(text[i + 1])) {
      out += escapeHtml(text[i + 1])
      i += 2
      continue
    }
    if (c === '`') {
      const end = text.indexOf('`', i + 1)
      if (end > i + 1) {
        out += `<code>${escapeHtml(text.slice(i + 1, end))}</code>`
        i = end + 1
        continue
      }
    }
    if (c === '[') {
      const m = matchAt(LINK, text, i)
      if (m) {
        out += anchor(m[2], inline(m[1]))
        i += m[0].length
        continue
      }
    }
    if (c === '<') {
      const m = matchAt(AUTOLINK, text, i)
      if (m) {
        out += anchor(m[1], escapeHtml(m[1]))
        i += m[0].length
        continue
      }
    }
    if (c === 'h' && !isWord(text[i - 1])) {
      const m = matchAt(BARE_URL, text, i)
      if (m) {
        const url = m[0].replace(TRAILING, '')
        out += anchor(url, escapeHtml(url))
        i += url.length
        continue
      }
    }
    const emphasis = EMPHASIS.find(([marker]) => text.startsWith(marker, i))
    if (emphasis && canOpen(text, i, emphasis[0])) {
      const [marker, tag] = emphasis
      const end = findClose(text, i + marker.length, marker)
      if (end !== null) {
        out += `<${tag}>${inline(text.slice(i + marker.length, end))}</${tag}>`
        i = end + marker.length
        continue
      }
    }
    out += escapeHtml(c)
    i++
  }
  return out
}

function canOpen(text, at, marker) {
  const next = text[at + marker.length]
  if (next === undefined || isSpace(next)) return false
  return !(marker[0] === '_' && isWord(text[at - 1]))
}

function findClose(text, from, marker) {
  let j = from
  while (true) {
    const end = text.indexOf(marker, j)
    if (end < 0) return null
    const escaped = text[end - 1] === '\\'
    const afterSpace = isSpace(text[end - 1])
    const intraWord = marker[0] === '_' && isWord(text[end + marker.length])
    const partOfLonger = marker.length === 1 && text[end + 1] === marker
    if (end > from && !escaped && !afterSpace && !intraWord && !partOfLonger) {
      let close = end
      while (marker.length === 2 && text[close + 2] === marker[0]) close++
      return close
    }
    j = partOfLonger ? end + 2 : end + 1
  }
}
