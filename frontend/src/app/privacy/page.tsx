import type { Metadata } from "next";
import Link from "next/link";

import { ANDROID, APP, SITE } from "@/lib/config";

const EMAIL = "xalilov.dev@gmail.com";
const TELEGRAM = "https://t.me/ibrohim_xalilov";
const GOOGLE_PRIVACY = "https://policies.google.com/privacy";
const GOOGLE_PARTNERS = "https://policies.google.com/technologies/partner-sites";

export const metadata: Metadata = {
  title: "Maxfiylik siyosati (Privacy policy)",
  description:
    "4000 Words ilovasi va 4000.uz sayti qanday ma'lumotlardan foydalanadi, ular nima uchun kerak va qanday o'chiriladi.",
  alternates: { canonical: "/privacy/" },
};

/*
 * Matn ilova kodiga mos bo'lishi shart: yangi SDK, ruxsat yoki akkaunt
 * qo'shilsa, ikkala til va sana yangilanadi, Play Console'dagi "Data safety"
 * ham shu bilan bir vaqtda o'zgaradi.
 */

function Section({
  title,
  children,
}: {
  title: string;
  children: React.ReactNode;
}) {
  return (
    <section className="mt-8">
      <h3 className="text-lg font-semibold">{title}</h3>
      <div
        className="mt-2 space-y-3 leading-relaxed"
        style={{ color: "var(--app-text-soft)" }}
      >
        {children}
      </div>
    </section>
  );
}

function A({ href, children }: { href: string; children: React.ReactNode }) {
  return (
    <a href={href} className="underline underline-offset-2">
      {children}
    </a>
  );
}

function Uzbek() {
  return (
    <article lang="uz">
      <p className="mt-6 leading-relaxed">
        Bu siyosat Google Play'dagi <b>{APP.name}</b> ilovasiga (
        <span className="break-all">{ANDROID.packageName}</span>) va 4000.uz
        saytiga tegishli. Ishlab chiquvchi: {APP.developer}.
      </p>
      <p className="mt-3 leading-relaxed">
        Qisqasi: ilovada ro'yxatdan o'tish yo'q, ism, telefon raqami yoki
        elektron pochta so'ralmaydi. O'rganish natijalaringiz telefoningizda
        qoladi. Reklama, statistika va bildirishnomalar uchun Google xizmatlari
        ishlatiladi, ular quyida yozilgan ma'lumotlarni oladi.
      </p>

      <Section title="Telefoningizda qoladigan ma'lumotlar">
        <p>
          O'rgangan so'zlaringiz, test natijalari va sozlamalar faqat
          telefoningizda saqlanadi, bizga yuborilmaydi va zaxira nusxaga ham
          qo'shilmaydi. Ilovani o'chirsangiz yoki ma'lumotlarini tozalasangiz,
          ular ham o'chadi.
        </p>
      </Section>

      <Section title="Reklama (Google AdMob)">
        <p>
          Ilova bepul bo'lgani uchun unda reklama bor. Reklamani Google
          ko'rsatadi. Buning uchun u reklama identifikatori, IP manzil (undan
          taxminiy joylashuv aniqlanadi), qurilma haqidagi ma'lumot va
          reklamani ko'rgan yoki bosganingizdan foydalanishi mumkin. Reklama
          sizga moslashtirilgan bo'lishi mumkin. Google reklama qismidagi
          xatolar va uning ishlash tezligi haqidagi texnik ma'lumotni ham
          oladi.
        </p>
        <p>
          Reklama identifikatorini telefon sozlamalaridagi Google bo'limidan
          yangilash yoki o'chirish mumkin. Batafsil:{" "}
          <A href={GOOGLE_PARTNERS}>Google ma'lumotlardan qanday foydalanadi</A>.
        </p>
      </Section>

      <Section title="Statistika (Google Analytics for Firebase)">
        <p>
          Ilova qanchalik ishlatilayotganini bilish uchun kerak. Ilova
          identifikatori, telefon modeli, Android va ilova versiyasi, til,
          mamlakat yoki shahar, ilova qachon va qancha ochilgani hamda qaysi
          havola orqali o'rnatilgani yig'iladi. Biz umumiy sonlarni ko'ramiz,
          ismingizni bilmaymiz.
        </p>
      </Section>

      <Section title="Yangiliklar, so'rovnomalar va bildirishnomalar (Firebase)">
        <p>
          <b>Yangiliklar</b> Google serveridan yuklanadi. Begona dasturlar
          kirmasligi uchun Google ilova va qurilmaning haqiqiyligini tekshiradi.
        </p>
        <p>
          <b>So'rovnoma:</b> qatnashsangiz, tasodifiy anonim raqam yaratiladi.
          Tanlagan javobingiz va vaqti shu raqam bilan saqlanadi, bir kishi bir
          marta ovoz berishi uchun.
        </p>
        <p>
          <b>Bildirishnomalar</b> uchun qurilmaga xabar yetkazadigan
          identifikator ishlatiladi. Ularni ilova sozlamalaridan yoki telefon
          sozlamalaridan o'chirib qo'yish mumkin.
        </p>
      </Section>

      <Section title="Talaffuz">
        <p>
          So'z va gaplarni telefoningizdagi ovoz dasturi (masalan, Google
          Speech Services) o'qiydi. Unga faqat o'qiladigan matn beriladi.
          Ilova mikrofondan foydalanmaydi.
        </p>
      </Section>

      <Section title="4000.uz sayti">
        <p>
          Saytda ro'yxatdan o'tish, reklama va statistika dasturi yo'q. Saytni
          Vercel xizmati ko'rsatadi, sahifa Telegram'ning bitta skriptini ham
          yuklaydi. Shuning uchun ularga IP manzilingiz va brauzeringiz
          haqidagi oddiy texnik ma'lumot yetib boradi.
        </p>
      </Section>

      <Section title="Ma'lumotlar kimga beriladi">
        <p>
          Ma'lumotlaringizni sotmaymiz. Ular yuqorida aytilgan xizmatlarga
          tushadi va boshqa mamlakatlardagi serverlarda saqlanishi mumkin.
          Google'ning o'z qoidalari:{" "}
          <A href={GOOGLE_PRIVACY}>Google maxfiylik siyosati</A>.
        </p>
      </Section>

      <Section title="Bolalar">
        <p>
          Bolalardan ism, manzil yoki aloqa ma'lumotlarini so'ramaymiz.
          Farzandingiz ma'lumoti haqida savolingiz bo'lsa, bizga yozing.
        </p>
      </Section>

      <Section title="O'chirish va savollar">
        <p>
          Telefondagi ma'lumotlarni ilovani o'chirib tozalaysiz. Boshqa
          ma'lumotni o'chirish yoki savol uchun yozing:{" "}
          <A href={`mailto:${EMAIL}`}>{EMAIL}</A> yoki{" "}
          <A href={TELEGRAM}>Telegram</A>. Akkaunt bo'lmagani uchun qaysi
          ma'lumot sizniki ekanini topishda yordamingiz kerak bo'lishi mumkin.
        </p>
        <p>
          Siyosat o'zgarsa, yangisi shu sahifada yangi sana bilan chiqadi.
        </p>
      </Section>
    </article>
  );
}

function English() {
  return (
    <article lang="en">
      <p className="mt-6 leading-relaxed">
        This policy applies to the <b>{APP.name}</b> app on Google Play (
        <span className="break-all">{ANDROID.packageName}</span>) and to the
        website 4000.uz. Developer: {APP.developer}.
      </p>
      <p className="mt-3 leading-relaxed">
        In short: the app has no sign-up and does not ask for your name, phone
        number or email. Your learning progress stays on your phone. Google
        services are used for ads, statistics and notifications, and they
        receive the data described below.
      </p>

      <Section title="Data that stays on your phone">
        <p>
          The words you have learned, your test results and your settings are
          stored only on your phone. They are not sent to us and are not
          included in backups. Uninstalling the app or clearing its data
          deletes them.
        </p>
      </Section>

      <Section title="Ads (Google AdMob)">
        <p>
          The app is free and shows ads served by Google. For this, Google may
          use your advertising ID, IP address (which gives an approximate
          location), device information and whether you saw or tapped an ad.
          Ads may be personalised. Google also receives technical data about
          crashes and performance of the ads component.
        </p>
        <p>
          You can reset or delete your advertising ID in the Google section of
          your phone's settings. More:{" "}
          <A href={GOOGLE_PARTNERS}>How Google uses information</A>.
        </p>
      </Section>

      <Section title="Statistics (Google Analytics for Firebase)">
        <p>
          This tells us how much the app is used. It collects an app instance
          identifier, phone model, Android and app version, language, country
          or city, when and for how long the app is opened, and which link led
          to the install. We see totals and do not know your name.
        </p>
      </Section>

      <Section title="News, polls and notifications (Firebase)">
        <p>
          <b>News</b> is loaded from Google's servers. To keep out other
          software, Google checks that the app and device are genuine.
        </p>
        <p>
          <b>Polls:</b> if you take part, a random anonymous ID is created.
          Your answer and its time are stored with that ID so that each person
          votes once.
        </p>
        <p>
          <b>Notifications</b> use an identifier that delivers messages to your
          device. You can turn them off in the app's settings or in your
          phone's settings.
        </p>
      </Section>

      <Section title="Pronunciation">
        <p>
          Words and sentences are read aloud by the speech engine on your phone
          (for example, Google Speech Services). It receives only the text to
          be read. The app does not use the microphone.
        </p>
      </Section>

      <Section title="The website 4000.uz">
        <p>
          The website has no sign-up, ads or analytics. It is hosted by Vercel
          and loads one script from Telegram, so they receive your IP address
          and basic technical information about your browser.
        </p>
      </Section>

      <Section title="Who receives the data">
        <p>
          We do not sell your data. It goes to the services named above and may
          be stored on servers in other countries. Google's own rules:{" "}
          <A href={GOOGLE_PRIVACY}>Google Privacy Policy</A>.
        </p>
      </Section>

      <Section title="Children">
        <p>
          We do not ask children for names, addresses or contact details. If
          you have a question about your child's data, write to us.
        </p>
      </Section>

      <Section title="Deletion and contact">
        <p>
          Uninstalling the app deletes the data on your phone. To ask a
          question or request deletion of other data, write to{" "}
          <A href={`mailto:${EMAIL}`}>{EMAIL}</A> or on{" "}
          <A href={TELEGRAM}>Telegram</A>. Because there are no accounts, we may
          need your help to find which data is yours.
        </p>
        <p>
          If this policy changes, the new version will be published on this
          page with a new date.
        </p>
      </Section>
    </article>
  );
}

export default function PrivacyPage() {
  return (
    <main className="mx-auto max-w-xl px-5 py-8">
      <Link
        href="/"
        className="inline-flex min-h-11 items-center font-semibold"
      >
        {SITE.name}
      </Link>

      <h1 className="mt-4 text-3xl font-bold tracking-tight">
        Maxfiylik siyosati
      </h1>
      <p className="mt-2 text-sm" style={{ color: "var(--app-text-soft)" }}>
        Oxirgi yangilanish: 2026-yil 26-dekabr ·{" "}
        <a href="#en" lang="en" className="underline underline-offset-2">
          Read in English
        </a>
      </p>

      <Uzbek />

      <h2
        id="en"
        lang="en"
        className="mt-14 border-t pt-10 text-3xl font-bold tracking-tight"
        style={{ borderColor: "var(--app-border)" }}
      >
        Privacy policy
      </h2>
      <p
        lang="en"
        className="mt-2 text-sm"
        style={{ color: "var(--app-text-soft)" }}
      >
        Last updated: 26 December 2026
      </p>

      <English />
    </main>
  );
}
