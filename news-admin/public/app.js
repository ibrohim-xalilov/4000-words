import { escapeHtml, toHtml } from './markdown.js'

const $ = (id) => document.getElementById(id)
const DRAFT_KEY = 'news-draft'
const MONTHS = ['yanvar', 'fevral', 'mart', 'aprel', 'may', 'iyun', 'iyul', 'avgust', 'sentabr', 'oktabr', 'noyabr', 'dekabr']

let state = { news: [] }
let editing = null // tahrirlanayotgan xabar, yangi bo'lsa null
let picked = null // tanlangan rasm: { url, base64 }
let options = ['', '']
let sampleVote = null // previewda bosib ko'rilgan variant
let savedForm = ''
let pushEdited = false // sarlavha yoki matn qo'lda yozilgan: matndan qayta olinmaydi
const votes = new Map()

async function api(path, method = 'GET', body) {
  let res
  try {
    res = await fetch(`/api/${path}`, { method, headers: { 'x-news-admin': '1' }, body: body && JSON.stringify(body) })
  } catch {
    throw new Error("Dastur o'chgan. Uni qayta ishga tushiring")
  }
  const json = await res.json()
  if (!res.ok) throw new Error(json.error)
  return json
}

// ---------- Forma ----------

const readForm = () => ({
  text: $('text').value,
  image: $('image').value.trim(),
  telegram: $('telegram').value.trim(),
  poll: $('hasPoll').checked ? { question: $('question').value, options: [...options], closed: $('closed').checked } : null,
})

function fillForm(post) {
  $('text').value = post?.text ?? ''
  $('image').value = post?.image ?? ''
  $('telegram').value = post?.telegram ?? ''
  $('hasPoll').checked = !!post?.poll
  $('question').value = post?.poll?.question ?? ''
  $('closed').checked = !!post?.poll?.closed
  options = [...(post?.poll?.options ?? ['', ''])]
  sampleVote = null
  setPicked(null)
  renderOptions()
}

const isDirty = () => !!picked || JSON.stringify(readForm()) !== savedForm

function setPicked(value) {
  if (picked) URL.revokeObjectURL(picked.url)
  picked = value
  $('image').disabled = !!value
  $('file').value = ''
  $('imageNote').textContent = value?.note ?? ''
}

function renderOptions() {
  $('options').replaceChildren(...options.map((value, i) => {
    const row = document.createElement('div')
    row.className = 'option'
    const input = document.createElement('input')
    input.value = value
    input.placeholder = `${i + 1}-variant`
    input.setAttribute('aria-label', input.placeholder)
    input.oninput = () => { options[i] = input.value }
    const remove = document.createElement('button')
    remove.type = 'button'
    remove.textContent = '✕'
    remove.title = "Variantni o'chirish"
    remove.disabled = options.length <= 2
    remove.onclick = () => { options.splice(i, 1); sampleVote = null; renderOptions(); changed() }
    row.append(input, remove)
    return row
  }))
}

/** Bildirishnoma matni xabarning o'zidan: birinchi qator sarlavha, keyingisi matn. */
function suggestPush() {
  if (pushEdited) return
  const plain = $('text').value.replace(/\[([^\]]+)]\([^)]*\)/g, '$1').replace(/^\s*(#+|[-*+>])\s+/gm, '').replace(/[*_`~]/g, '')
  const [first, ...rest] = plain.split('\n').map((l) => l.trim()).filter(Boolean)
  const question = $('hasPoll').checked ? $('question').value.trim() : ''
  const body = rest.join(' ') || question
  $('pushTitle').value = (body && first ? first : 'Yangi xabar').slice(0, 80)
  $('pushBody').value = (body || first || '').slice(0, 160)
}

function renderPush() {
  suggestPush()
  // Yangi xabarda belgi qo'yiladi, e'lon qilinganida alohida tugma bilan yuboriladi
  $('notify').hidden = !!editing
  $('notifyLabel').lastChild.textContent = editing ? 'Bildirishnoma' : ' Bildirishnoma ham yuborilsin'
  const shown = !!editing || $('notify').checked
  $('push').hidden = !shown
  $('pushNow').hidden = !editing || editing.deleted
  $('pushNote').textContent = editing?.notifiedAt ? `Yuborilgan: ${day(new Date(editing.notifiedAt))}, ${time(new Date(editing.notifiedAt))}` : ''
  $('notification').hidden = !shown || (!!editing && !pushEdited)
  $('notificationTitle').textContent = $('pushTitle').value
  $('notificationBody').textContent = $('pushBody').value
}

const readPush = () => ({ title: $('pushTitle').value, body: $('pushBody').value })

function open(post) {
  pushEdited = false
  $('notify').checked = false
  editing = post
  fillForm(post ?? JSON.parse(localStorage.getItem(DRAFT_KEY) ?? 'null'))
  savedForm = JSON.stringify(readForm())
  $('heading').textContent = post ? 'Xabarni tahrirlash' : 'Yangi xabar'
  $('submit').textContent = post ? 'Saqlash' : "E'lon qilish"
  $('toggleDeleted').hidden = $('remove').hidden = !post
  $('toggleDeleted').textContent = post?.deleted ? "Ilovada qayta ko'rsatish" : 'Ilovadan yashirish'
  say('')
  render()
  if (post?.poll && !votes.has(post.id)) loadVotes(post.id)
}

async function loadVotes(id) {
  try {
    votes.set(id, (await api(`news/${id}/votes`)).votes)
    render()
  } catch (error) {
    say(error.message, 'error')
  }
}

/** Saqlanmagan o'zgarish yo'qolmasin (yangi xabar qoralamasi o'zi saqlanadi, rasmdan tashqari). */
async function switchTo(post) {
  const loses = editing ? isDirty() : !!picked
  if (loses && !(await ask(editing ? "O'zgarishlar saqlanmagan. Tashlab ketaymi?" : 'Tanlangan rasm qoralamada saqlanmaydi. Davom etaymi?'))) return
  open(post)
}

function changed() {
  $('poll').hidden = !$('hasPoll').checked
  if (!editing) localStorage.setItem(DRAFT_KEY, JSON.stringify(readForm()))
  renderPush()
  renderFeed()
}

function say(text, kind = '') {
  $('message').textContent = text
  $('message').className = kind
}

function ask(text) {
  $('confirmText').textContent = text
  $('confirm').returnValue = ''
  $('confirm').showModal()
  return new Promise((resolve) => {
    $('confirm').onclose = () => resolve($('confirm').returnValue === 'ok')
  })
}

// ---------- Ko'rinish ----------

const pad = (n) => String(n).padStart(2, '0')
const time = (d) => `${pad(d.getHours())}:${pad(d.getMinutes())}`
function day(d) {
  const now = new Date()
  const yesterday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1)
  if (d.toDateString() === now.toDateString()) return 'Bugun'
  if (d.toDateString() === yesterday.toDateString()) return 'Kecha'
  const base = `${d.getDate()}-${MONTHS[d.getMonth()]}`
  return d.getFullYear() === now.getFullYear() ? base : `${d.getFullYear()}-yil ${base}`
}

function pollHtml(poll, counts, mine, interactive) {
  const total = counts?.reduce((a, b) => a + b, 0) ?? 0
  const results = counts && (mine !== null || poll.closed)
  const choices = poll.options.map((option, i) => {
    const percent = total ? ((counts?.[i] ?? 0) / total) * 100 : 0
    return `<button type="button" class="choice" ${interactive && !poll.closed ? `data-vote="${i}"` : 'disabled'}>${results
      ? `<i class="fill" style="width:${percent}%"></i><span class="percent">${Math.round(percent)}%</span>` : '<i class="dot"></i>'
    }<span class="label">${escapeHtml(option.trim() || `${i + 1}-variant`)}</span>${results && mine === i
      ? '<svg width="16" height="16" viewBox="0 0 24 24"><path fill="var(--primary)" d="M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z"/></svg>' : ''}</button>`
  })
  const footer = !results ? 'Ovoz bering' : total ? `${total} ta ovoz` : "Hali ovoz yo'q"
  return [`<div class="poll">${poll.question.trim() ? `<b>${escapeHtml(poll.question.trim())}</b>` : ''}
    <small>Anonim so'rovnoma${poll.closed ? ' · yakunlangan' : ''}</small>${choices.join('')}</div>`, footer]
}

function bubble(post, isDraft) {
  const real = votes.get(post.id)
  const mine = isDraft ? sampleVote : null
  const counts = post.poll?.options.map((_, i) => (real?.[i] ?? 0) + (mine === i ? 1 : 0))
  const [poll, footer] = post.poll ? pollHtml(post.poll, counts, mine, isDraft) : ['', '']
  return `<div class="bubble">
    ${post.image ? `<img src="${escapeHtml(post.image)}" alt="">` : ''}
    ${post.text?.trim() ? `<div class="body">${toHtml(post.text)}</div>` : ''}${poll}
    <div class="foot"><span>${footer}</span><span>${time(post.date)}</span></div>
    ${post.telegram ? `<div class="comment"><svg width="18" height="18" viewBox="0 0 24 24"><path fill="currentColor" d="M20,2H4c-1.1,0 -2,0.9 -2,2v18l4,-4h14c1.1,0 2,-0.9 2,-2V4c0,-1.1 -0.9,-2 -2,-2zM20,16H6l-2,2V4h16v12z"/></svg><span>Izoh qoldirish</span><svg width="18" height="18" viewBox="0 0 960 960"><path fill="currentColor" d="M504,480L348,324q-11,-11 -11,-28t11,-28q11,-11 28,-11t28,11l184,184q6,6 8.5,13t2.5,15q0,8 -2.5,15t-8.5,13L404,692q-11,11 -28,11t-28,-11q-11,-11 -11,-28t11,-28l156,-156Z"/></svg></div>` : ''}
  </div>`
}

function renderFeed() {
  const form = readForm()
  const draft = { ...form, id: editing?.id, date: editing?.date ?? new Date(), image: picked?.url ?? form.image }
  const hasDraft = draft.text.trim() || draft.image || draft.poll
  const feed = state.news.filter((p) => !p.deleted && !p.old && p.id !== editing?.id)
  if (hasDraft) feed.push(draft)
  feed.sort((a, b) => a.date - b.date)

  const scroll = $('feed').scrollTop
  $('feed').innerHTML = feed.map((post, i) => `<div class="item" ${post === draft ? 'id="draft"' : ''}>
    ${i && feed[i - 1].date.toDateString() === post.date.toDateString() ? '' : `<span class="chip">${day(post.date)}</span>`}
    ${bubble(post, post === draft)}</div>`).join('') || '<span class="chip empty">Hozircha yangiliklar yo\'q</span>'
  for (const img of $('feed').querySelectorAll('img')) {
    const fit = () => { img.style.aspectRatio = 1 / Math.min(1.25, Math.max(0.4, img.naturalHeight / img.naturalWidth)) }
    img.onload = () => { fit(); showDraft() }
    img.onerror = () => {
      if (img.closest('#draft')) $('imageNote').textContent = "Rasm ochilmadi: ilovada ham ko'rinmaydi. Havolani tekshiring"
      img.remove()
    }
  }
  $('feed').scrollTop = scroll
  showDraft()
}

function showDraft() {
  const draft = $('draft')
  if (draft) $('feed').scrollTop = draft.offsetTop - $('feed').offsetTop + Math.min(0, draft.offsetHeight - $('feed').clientHeight)
  else $('feed').scrollTop = $('feed').scrollHeight
}

function renderPosts() {
  $('posts').replaceChildren(...state.news.map((post) => {
    const button = document.createElement('button')
    button.className = `post${post.id === editing?.id ? ' active' : ''}${post.deleted ? ' deleted' : ''}`
    const title = post.text?.replace(/[*_#`]/g, '').trim() || post.poll?.question || 'Rasm'
    const tags = [`${day(post.date)}, ${time(post.date)}`, post.poll && "so'rovnoma", post.image && 'rasm', post.notifiedAt && 'bildirishnoma yuborilgan', post.deleted && 'yashirilgan', post.old && !post.deleted && 'ilovada chiqmaydi (eski)']
    button.innerHTML = `<span class="title">${escapeHtml(title)}</span><small>${tags.filter(Boolean).join(' · ')}</small>`
    button.onclick = () => switchTo(post)
    return button
  }))
  if (!state.news.length) $('posts').textContent = "Hozircha xabar yo'q"
}

function render() {
  $('poll').hidden = !$('hasPoll').checked
  renderPosts()
  renderPush()
  renderFeed()
}

async function load() {
  state = await api('state')
  // Sanasi timestamp bo'lmagan hujjatni ilova ham ko'rsatmaydi
  state.news = state.news.map((p) => ({ ...p, date: new Date(p.date) })).filter((p) => !Number.isNaN(+p.date))
  votes.clear()
  $('mode').textContent = state.demo ? "SINOV REJIMI: hech narsa haqiqatda e'lon qilinmaydi" : `Haqiqiy ilova (${state.project})`
  $('mode').className = state.demo ? 'demo' : ''
  $('pick').disabled = !state.canUpload
}

// ---------- Rasm ----------

/** Eni ko'pi bilan 1080 px, hajmi 300 KB atrofida JPG (assets/docs/news.md dagi tavsiya). */
async function pickImage(file) {
  const source = await createImageBitmap(file).catch(() => { throw new Error("Bu rasmni ochib bo'lmadi") })
  const scale = Math.min(1, 1080 / source.width)
  const canvas = document.createElement('canvas')
  canvas.width = Math.round(source.width * scale)
  canvas.height = Math.round(source.height * scale)
  const ctx = canvas.getContext('2d')
  ctx.fillStyle = '#fff'
  ctx.fillRect(0, 0, canvas.width, canvas.height)
  ctx.drawImage(source, 0, 0, canvas.width, canvas.height)
  let blob
  for (const quality of [0.88, 0.8, 0.7, 0.6]) {
    blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', quality))
    if (blob.size <= 300 * 1024) break
  }
  const bytes = new Uint8Array(await blob.arrayBuffer())
  let binary = ''
  for (let i = 0; i < bytes.length; i += 0x8000) binary += String.fromCharCode(...bytes.subarray(i, i + 0x8000))
  const small = source.width < 1080 ? ". Eni 1080 px dan kichik, xira chiqishi mumkin" : ''
  setPicked({ url: URL.createObjectURL(blob), base64: btoa(binary), note: `${canvas.width}×${canvas.height}, ${Math.round(blob.size / 1024)} KB${small}` })
  changed()
}

// ---------- Hodisalar ----------

async function run(action) {
  $('submit').disabled = $('toggleDeleted').disabled = $('remove').disabled = $('pushNow').disabled = $('pushTest').disabled = true
  try {
    await action()
  } catch (error) {
    say(error.message, 'error')
  } finally {
    $('submit').disabled = $('toggleDeleted').disabled = $('remove').disabled = $('pushNow').disabled = $('pushTest').disabled = false
  }
}

$('editor').onsubmit = (event) => {
  event.preventDefault()
  run(async () => {
    const question = editing
      ? "Xabar o'zgartirilsinmi?\nFoydalanuvchilarga bir kun ichida yetib boradi."
      : `Xabar hamma foydalanuvchilarga e'lon qilinsinmi?${$('notify').checked ? '\nBildirishnoma ham yuboriladi.' : ''}`
    if (!(await ask(state.demo ? `${question}\n(Sinov rejimi)` : question))) return
    const push = !editing && $('notify').checked ? readPush() : null
    if (push && (!push.title.trim() || !push.body.trim())) throw new Error('Bildirishnoma sarlavhasi va matnini yozing')
    say('Yuborilmoqda…')
    const body = { draft: readForm(), newImage: picked?.base64 }
    const { id } = await api(editing ? `news/${editing.id}` : 'news', editing ? 'PUT' : 'POST', body)
    const wasNew = !editing
    if (wasNew) localStorage.removeItem(DRAFT_KEY)
    setPicked(null)
    // Xabar allaqachon e'lon bo'lgan: bildirishnoma ketmasa ham u ikkinchi marta yaratilmasin
    const pushError = push && await api(`news/${id}/push`, 'POST', push).then(() => null, (error) => error)
    await load()
    open(state.news.find((p) => p.id === id) ?? null)
    if (pushError) say(`E'lon qilindi, lekin: ${pushError.message}`, 'error')
    else say(!wasNew ? 'Saqlandi' : push ? "E'lon qilindi, bildirishnoma yuborildi" : "E'lon qilindi", 'ok')
  })
}

$('toggleDeleted').onclick = () => run(async () => {
  const { id, deleted } = editing
  const question = deleted ? "Xabar ilovada qayta ko'rsatilsinmi?" : 'Xabar ilovadan yashirilsinmi?\nKeyin qaytarish mumkin.'
  if (!(await ask(`${question}${isDirty() ? "\nSaqlanmagan o'zgarishlar yo'qoladi." : ''}`))) return
  await api(`news/${id}/deleted`, 'PUT', { deleted: !deleted })
  await load()
  open(state.news.find((p) => p.id === id) ?? null)
  say(deleted ? "Qayta ko'rsatildi" : 'Yashirildi. Foydalanuvchilarda bir kun ichida yo‘qoladi', 'ok')
})

$('remove').onclick = () => run(async () => {
  const { id } = editing
  const title = document.querySelector('.post.active .title').textContent.slice(0, 60)
  if (!(await ask(`"${title}" butunlay o'chirilsinmi?\nMatni, so'rovnomasi va ovozlari qaytarib bo'lmaydigan qilib o'chadi.`))) return
  await api(`news/${id}`, 'DELETE')
  await load()
  open(null)
  say("Butunlay o'chirildi. Foydalanuvchilarda bir kun ichida yo'qoladi", 'ok')
})

function insert(before, after = '') {
  const area = $('text')
  const { selectionStart: from, selectionEnd: to, value } = area
  area.focus()
  // execCommand: Ctrl+Z ishlashda davom etadi
  document.execCommand('insertText', false, before + value.slice(from, to) + after)
  if (from === to) area.selectionStart = area.selectionEnd = from + before.length
}

$('pushTest').onclick = () => run(async () => {
  await api('push-test', 'POST', readPush())
  say(state.demo ? 'Sinov rejimi: haqiqatda yuborilmadi' : 'Sinov Debug va Perf ilovalarga yuborildi', 'ok')
})
$('pushNow').onclick = () => run(async () => {
  const again = editing.notifiedAt ? '\nBu xabar haqida avval ham yuborilgan.' : ''
  if (!(await ask(`Bildirishnoma hamma obunachilarga yuborilsinmi?${again}\n\n${$('pushTitle').value}\n${$('pushBody').value}`))) return
  const { id } = editing
  await api(`news/${id}/push`, 'POST', readPush())
  const post = state.news.find((p) => p.id === id)
  post.notifiedAt = editing.notifiedAt = new Date()
  render()
  say('Bildirishnoma yuborildi', 'ok')
})
$('pushTitle').oninput = $('pushBody').oninput = () => { pushEdited = true }
$('new').onclick = () => switchTo(null)
$('editor').oninput = changed
$('hasPoll').onchange = changed
$('addOption').onclick = () => { options.push(''); renderOptions(); changed(); $('options').lastChild.firstChild.focus() }
$('pick').onclick = () => $('file').click()
$('file').onchange = () => $('file').files[0] && pickImage($('file').files[0]).catch((e) => say(e.message, 'error'))
$('image').oninput = () => { $('imageNote').textContent = '' }
$('clearImage').onclick = () => { setPicked(null); $('image').value = ''; changed() }
$('dark').onclick = () => { $('dark').textContent = document.querySelector('.phone').classList.toggle('dark') ? 'Kunduzgi' : 'Tungi' }
$('feed').onclick = (event) => {
  const choice = event.target.closest('[data-vote]')
  if (choice) { sampleVote = sampleVote === +choice.dataset.vote ? null : +choice.dataset.vote; renderFeed() }
}
for (const button of document.querySelectorAll('.tools button')) {
  button.onclick = () => {
    if (button.dataset.wrap) insert(button.dataset.wrap, button.dataset.wrap)
    else if (button.dataset.line) insert(button.dataset.line)
    else insert('[', '](https://)')
  }
}
$('text').onkeydown = (event) => {
  const marker = { b: '**', i: '*' }[event.key.toLowerCase()]
  if (event.ctrlKey && marker) { event.preventDefault(); insert(marker, marker) }
}
window.onbeforeunload = (event) => { if (editing ? isDirty() : picked) event.preventDefault() }

load().then(() => open(null)).catch((error) => { open(null); say(error.message, 'error') })
