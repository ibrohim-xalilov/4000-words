# Yangiliklarni boshqarish

Ilovadagi "Yangiliklar" bo'limi uchun lokal dastur: xabar yozish, tahrirlash, yashirish, so'rovnoma natijasi va ilovadagidek preview. Faqat shu kompyuterda ishlaydi, tashqaridan ochilmaydi.

## Ochish

`ochish.cmd` ni ikki marta bosing (yoki `npm start`) va http://localhost:4747 ga kiring. To'xtatish: qora oynani yopish. Node 22 yoki yangisi kerak.

Kalit qo'yilmagan bo'lsa **sinov rejimida** ochiladi: hammasini bosib ko'rish mumkin, hech narsa e'lon qilinmaydi. Kalit bo'lsa ham sinov rejimi kerak bo'lsa: `npm run demo`.

## Kalit (bir marta)

1. Firebase konsoli → ⚙ Project settings → **Service accounts** → **Generate new private key**.
2. Yuklangan faylni shu nom bilan saqlang: `C:\Users\<siz>\.4000-words\service-account.json`
3. Dasturni qayta oching: tepada "Haqiqiy ilova" yozuvi chiqadi.

> ⚠️ Bu kalit bazaga to'liq ruxsat beradi, repo esa ochiq. Uni loyiha papkasiga qo'ymang va hech kimga yubormang. Tarqalib ketsa, Google Cloud konsolidan (IAM → Service accounts → Keys) o'chiring.

Boshqa joydagi kalit uchun `NEWS_KEY` muhit o'zgaruvchisiga yo'lini yozing. Rasm yuklash `../assets/.env` dagi R2 sozlamasidan foydalanadi.

## Yashirish va butunlay o'chirish

- **Ilovadan yashirish** vaqtincha: xabar bazada turadi, istalgan payt qaytarasiz.
- **Butunlay o'chirish** qaytarilmaydi: matn, so'rovnoma va ovozlar o'chadi, bazada faqat `date` va `deleted: true` qoladi. Shu belgi tufayli xabar uni avval yuklab olgan telefonlardan ham yo'qoladi. Hujjatni konsoldan o'chirsangiz, ularda qolib ketishi mumkin.
- Belgidan keyin kamida 30 ta yangi xabar chiqqach, dastur uni o'zi tozalaydi (ochilganda tekshiradi).
- R2'dagi rasm fayli o'chmaydi, faqat havolasi o'chadi.

## Bildirishnoma

- **Bildirishnoma ham yuborilsin** belgisi qo'yilsa, xabar bilan birga hamma obunachiga boradi. E'lon qilingan xabar uchun keyin ham yuborsa bo'ladi.
- **Sinov yuborish** faqat Debug, Perf va Staging ilovalarga boradi (`news_test` mavzusi), foydalanuvchilarga bormaydi.
- Uni bildirishnomasi bor versiyaga yangilagan va ruxsat bergan foydalanuvchilar oladi. Ilova ochiq turganda bildirishnoma chiqmaydi, faqat "o'qilmagan" belgisi paydo bo'ladi.

## Bilib qo'ying

- Yangi xabar darhol e'lon bo'ladi, sanasini server qo'yadi. Tahrir va yashirish foydalanuvchilarga bir kun ichida yetadi.
- Ovoz berilgan so'rovnomada variantni o'chirish yoki joyini almashtirish taqiqlangan: ovozlar tartib raqami bilan saqlanadi.
- Preview ranglar va shriftni ilova kodidan oladi. `public/markdown.js` esa `NewsMarkdown.kt` nusxasi: biri o'zgarsa, ikkinchisini ham o'zgartiring.

Testlar: `npm test`. Firestore bilan: `firebase emulators:exec --only firestore "npm test"` (Java 21+).
