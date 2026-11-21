/*
 * Natija ekranidagi yulduz ovozlarini (kalimba) generatsiya qiladi:
 *   node android/tools/sounds/render-star-sounds.js
 * Natija: app/src/main/res/raw/result_star_1.wav … result_star_3.wav (44.1 kHz, mono, 16-bit).
 * Har yulduz bir pog'ona balandroq (C6, E6, G6), uchinchisiga yuqori C7 qo'shiladi.
 */
const fs = require('fs');
const path = require('path');

const SR = 44100;
const env = (x, atk, dec) => (x < atk ? x / atk : Math.exp(-(x - atk) / dec));

/* Additiv tovush: har obertonning o'z so'nishi bor. p: [nisbat, balandlik, so'nish ko'paytuvchisi] */
function addVoice(out, v) {
  const s0 = Math.round(v.t * SR), n = Math.round(v.dur * SR), fade = Math.round(0.01 * SR);
  for (let i = 0; i < n && s0 + i < out.length; i++) {
    const x = i / SR;
    let y = 0;
    for (const p of v.p) y += p[1] * Math.sin(2 * Math.PI * v.f * p[0] * x) * env(x, v.atk, v.dec * p[2]);
    out[s0 + i] += v.a * y * (i > n - fade ? (n - i) / fade : 1);
  }
}

/* Freeverb (mono, soddalashtirilgan): yengil xona aks-sadosi */
function reverb(x, mix, size, damp, fb) {
  const combs = [1116, 1188, 1277, 1356, 1422, 1491].map(d => ({ b: new Float64Array(Math.round(d * size)), i: 0, s: 0 }));
  const aps = [556, 441, 341].map(d => ({ b: new Float64Array(d), i: 0 }));
  const y = new Float64Array(x.length);
  for (let n = 0; n < x.length; n++) {
    let acc = 0;
    const inp = x[n] * 0.15;
    for (const c of combs) {
      const o = c.b[c.i];
      c.s = o * (1 - damp) + c.s * damp;
      c.b[c.i] = inp + c.s * fb;
      c.i = (c.i + 1) % c.b.length;
      acc += o;
    }
    for (const a of aps) {
      const o = a.b[a.i], v = acc + o * 0.5;
      a.b[a.i] = v;
      a.i = (a.i + 1) % a.b.length;
      acc = o - v * 0.5;
    }
    y[n] = x[n] + mix * acc;
  }
  return y;
}

function render(spec) {
  const len = Math.round(spec.len * SR);
  let out = new Float64Array(len);
  spec.v.forEach(v => addVoice(out, v));
  out = reverb(out, spec.rev, spec.size, 0.3, 0.82);
  const fo = Math.round(0.05 * SR);
  for (let i = 0; i < len; i++) {
    out[i] = Math.tanh(out[i] * spec.gain);
    if (i > len - fo) out[i] *= (len - i) / fo;
  }
  return out;
}

const KALIMBA = [[1, 1, 1], [5.9, 0.10, 0.12], [2, 0.06, 0.45]];
const kal = (t, f, a, dec = 0.42) => ({ t, f, a, atk: 0.002, dec, dur: dec * 5, p: KALIMBA });
const NOTES = [1046.5, 1318.51, 1567.98]; // C6, E6, G6
const BUMP = [1, 1.06, 1.14];

function star(i) {
  const v = [kal(0, NOTES[i], 0.3 * BUMP[i])];
  if (i === 2) v.push(kal(0.07, 2093, 0.14, 0.35)); // C7
  return { len: 1.8, rev: 0.25, size: 0.9, gain: 2.4, v };
}

function wav(samples) {
  const data = Buffer.alloc(samples.length * 2);
  samples.forEach((s, i) => data.writeInt16LE(Math.round(Math.max(-1, Math.min(1, s)) * 32767), i * 2));
  const h = Buffer.alloc(44);
  h.write('RIFF', 0); h.writeUInt32LE(36 + data.length, 4); h.write('WAVE', 8);
  h.write('fmt ', 12); h.writeUInt32LE(16, 16); h.writeUInt16LE(1, 20); h.writeUInt16LE(1, 22);
  h.writeUInt32LE(SR, 24); h.writeUInt32LE(SR * 2, 28); h.writeUInt16LE(2, 32); h.writeUInt16LE(16, 34);
  h.write('data', 36); h.writeUInt32LE(data.length, 40);
  return Buffer.concat([h, data]);
}

const outDir = path.join(__dirname, '..', '..', 'app', 'src', 'main', 'res', 'raw');
for (let i = 0; i < 3; i++) {
  const file = path.join(outDir, `result_star_${i + 1}.wav`);
  fs.writeFileSync(file, wav(render(star(i))));
  console.log(file);
}
