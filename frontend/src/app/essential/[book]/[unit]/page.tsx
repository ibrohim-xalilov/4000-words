import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";

import { AppRedirect } from "@/components/AppRedirect";
import { EssentialFooter } from "@/components/EssentialFooter";
import { UnitQuiz } from "@/components/UnitQuiz";
import { WordList } from "@/components/WordList";
import { SITE } from "@/lib/config";
import { findUnit, UNITS } from "@/lib/essential";

export const dynamicParams = false;

export function generateStaticParams() {
  return UNITS.map(({ book, unit }) => ({ book: `${book}`, unit: `${unit}` }));
}

type Props = { params: Promise<{ book: string; unit: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { book, unit } = await params;
  const data = findUnit(book, unit);
  if (!data) return {};

  const title = `4000 Essential English Words ${book}, Unit ${unit} tarjimasi bilan`;
  const first = data.words.slice(0, 4).map((w) => w.en).join(", ");
  const description = `Essential ${book}, Unit ${unit}: ${data.words.length} ta inglizcha so'zning o'zbekcha tarjimasi, talaffuzi va misollari, oxirida test. ${first} va boshqalar.`;
  const path = `/essential/${book}/${unit}/`;
  return {
    title,
    description,
    alternates: { canonical: path },
    openGraph: {
      type: "article",
      url: `${SITE.url}${path}`,
      siteName: SITE.name,
      locale: SITE.locale,
      title,
      description,
    },
  };
}

export default async function UnitPage({ params }: Props) {
  const { book, unit } = await params;
  const data = findUnit(book, unit);
  if (!data) notFound();

  return (
    <main className="mx-auto max-w-xl px-5 py-8">
      <nav className="flex items-center gap-2" aria-label="Sahifa yo'li">
        <Link
          href="/"
          className="inline-flex min-h-11 items-center font-semibold"
        >
          {SITE.name}
        </Link>
        <span aria-hidden style={{ color: "var(--app-text-soft)" }}>
          /
        </span>
        <Link
          href={`/essential/${book}/`}
          className="inline-flex min-h-11 items-center font-semibold"
        >
          Essential {book}
        </Link>
      </nav>

      <header className="mt-4">
        <h1 className="text-3xl font-bold leading-tight tracking-tight text-balance">
          Essential {book}, Unit {unit}: so'zlar tarjimasi bilan
        </h1>
        <p
          className="mt-3 leading-relaxed"
          style={{ color: "var(--app-text-soft)" }}
        >
          «4000 Essential English Words {book}» kitobining {unit}-unitidagi
          so'zlar: o'zbekcha tarjimasi, talaffuzi va misol gaplar.
        </p>
      </header>

      <section className="mt-8">
        <WordList words={data.words} />
      </section>

      <section
        className="mt-8 rounded-2xl p-5"
        style={{ background: "var(--app-surface)" }}
      >
        <h2 className="mb-1 text-xl font-semibold">O'zingizni sinang</h2>
        <UnitQuiz words={data.words} />
      </section>

      <nav className="mt-6 flex justify-between gap-3" aria-label="Unitlar">
        {[
          { to: data.unit - 1, label: `← Unit ${data.unit - 1}` },
          { to: data.unit + 1, label: `Unit ${data.unit + 1} →` },
        ].map(({ to, label }) =>
          findUnit(book, `${to}`) ? (
            <Link
              key={to}
              href={`/essential/${book}/${to}/`}
              className="inline-flex min-h-11 items-center rounded-xl border px-4 font-semibold transition hover:border-brand"
              style={{ borderColor: "var(--app-border)" }}
            >
              {label}
            </Link>
          ) : (
            <span key={to} />
          ),
        )}
      </nav>

      <section className="mt-12">
        <h2 className="text-xl font-semibold text-balance">
          So'zlar esdan chiqmasligi uchun
        </h2>
        <p
          className="mt-2 leading-relaxed"
          style={{ color: "var(--app-text-soft)" }}
        >
          Bepul ilovada hamma unit bor. Ko'p xato qilgan so'zlaringizni eslab
          qoladi va testlarda tez-tez so'raydi.
        </p>
        <AppRedirect
          utm={`utm_source=website&utm_medium=organic&utm_campaign=essential-${book}-${unit}`}
        />
        <p
          className="mt-3 text-center text-sm"
          style={{ color: "var(--app-text-soft)" }}
        >
          Android uchun, bepul.
        </p>
      </section>

      <EssentialFooter note="Mustaqil loyiha, kitob nashriyoti bilan bog'liq emas. Misol gaplarni o'zimiz yozganmiz." />
    </main>
  );
}
