// Ranglar to'g'ridan-to'g'ri ilovaning Color.kt faylidan: ilovada o'zgarsa preview ham o'zgaradi.
export function themeCss(kotlin) {
  const palette = (name) => {
    const body = kotlin.split(`val ${name} = AppColors(`)[1]
    if (!body) throw new Error(`Color.kt da ${name} topilmadi`)
    return [...body.split('\n)')[0].matchAll(/^\s*(\w+) = Color\(0x([0-9A-Fa-f]{2})([0-9A-Fa-f]{6})\)/gm)]
      .map(([, key, alpha, rgb]) => `--${key}:#${rgb}${alpha};`).join('')
  }
  return `.phone{${palette('LightAppColors')}}\n.phone.dark{${palette('DarkAppColors')}}\n`
}
