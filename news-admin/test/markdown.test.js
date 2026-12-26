// NewsMarkdownTest.kt dagi holatlar: preview ilovadagidek chiqishi kerak.
import test from 'node:test'
import assert from 'node:assert/strict'
import { toHtml } from '../public/markdown.js'

const unescape = (s) => s.replace(/&#(\d+);/g, (_, n) => String.fromCharCode(n))
const text = (md) => unescape(toHtml(md)
  .replaceAll('</div></div><div class="md-block">', '\n\n').replaceAll('</div><div class="md-line">', '\n').replace(/<[^>]+>/g, ''))
const tag = (md, name) => [...toHtml(md).matchAll(new RegExp(`<${name}\\b[^>]*>(.*?)</${name}>`, 'g'))].map((m) => unescape(m[1].replace(/<[^>]+>/g, '')))

test('qatorlar va paragraflar', () => {
  assert.equal(text('one\ntwo'), 'one\ntwo')
  assert.equal(text('one\n\n\ntwo'), 'one\n\ntwo')
})
test('qalin, qiya, chizilgan, kod', () => {
  const md = '**b** *i* _u_ ~~s~~ `c`'
  assert.equal(text(md), 'b i u s c')
  assert.deepEqual([tag(md, 'b'), tag(md, 'i'), tag(md, 's'), tag(md, 'code')], [['b'], ['i', 'u'], ['s'], ['c']])
  assert.equal(text('**bold *both***'), 'bold both')
  assert.deepEqual(tag('**bold *both***', 'i'), ['both'])
})
test('yopilmagan va ekranlangan belgilar', () => {
  assert.equal(text('2 * 3 = 6 and snake_case_name'), '2 * 3 = 6 and snake_case_name')
  assert.equal(text('**not closed'), '**not closed')
  assert.equal(text('\\*star\\* and \\_under\\_'), '*star* and _under_')
})
test('havolalar', () => {
  const md = '[Kanal](https://t.me/dictup), <https://4000.uz> va https://example.com/a.'
  assert.equal(text(md), 'Kanal, https://4000.uz va https://example.com/a.')
  assert.deepEqual(tag(md, 'a'), ['Kanal', 'https://4000.uz', 'https://example.com/a'])
})
test("ro'yxat, sarlavha, iqtibos, kod bloki", () => {
  assert.equal(text('- one\n* two\n1. first'), '•  one\n•  two\n1. first')
  assert.match(toHtml('## Yangilik\nmatn'), /<b style="font-size:1.5em">Yangilik<\/b>/)
  assert.equal(text('> iqtibos'), 'iqtibos')
  assert.equal(toHtml('```\na\n\nb\n```').match(/md-block/g).length, 1)
})
test('HTML va xavfli havola ishlamaydi', () => {
  assert.doesNotMatch(toHtml('<img src=x onerror=alert(1)> [a](javascript:alert) [b](https://x"onclick=1)'), /<img|href="javascript|"onclick/)
})
