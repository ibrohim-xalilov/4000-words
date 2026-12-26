import { ChevronRight } from "lucide-react";
import type { Metadata } from "next";
import Link from "next/link";

import { AppRedirect } from "@/components/AppRedirect";
import { EssentialFooter } from "@/components/EssentialFooter";
import { SITE } from "@/lib/config";
import { BOOKS, bookUnits } from "@/lib/essential";

export const dynamicParams = false;

export function generateStaticParams() {
  return BOOKS.map((book) => ({ book: `${book}` }));
}

type Props = { params: Promise<{ book: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { book } = await params;
  const title = `4000 Essential English Words ${book} tarjimasi bilan`;
  const first = bookUnits(Number(book))[0].words.join(", ");
  const description = `Essential ${book} kitobining 30 ta uniti va 600 ta so'zi o'zbekcha tarjimasi bilan: ${first} va boshqalar.`;
  const path = `/essential/${book}/`;
  return {
    title,
    description,
    alternates: { canonical: path },
    openGraph: {
      type: "website",
      url: `${SITE.url}${path}`,
      siteName: SITE.name,
      locale: SITE.locale,
      title,
      description,
    },
  };
}

export default async function BookPage({ params }: Props) {
  const { book } = await params;
  const units = bookUnits(Number(book));
  const allReady = units.every((u) => u.ready);

  return (
    <main className="mx-auto max-w-xl px-5 py-8">
      <Link
        href="/"
        className="inline-flex min-h-11 items-center font-semibold"
      >
        {SITE.name}
      </Link>

      <header className="mt-4">
        <h1 className="text-3xl font-bold leading-tight tracking-tight text-balance">
          Essential {book}: so'zlar tarjimasi bilan
        </h1>
        <p
          className="mt-3 leading-relaxed"
          style={{ color: "var(--app-text-soft)" }}
        >
          «4000 Essential English Words {book}» kitobida 30 ta unit, 600 ta
          so'z bor. Hammasi tarjimasi, talaffuzi va testlari bilan bepul
          ilovada.
          {allReady && " Unitni tanlab, shu yerda ham o'rganishingiz mumkin."}
        </p>
      </header>

      <AppRedirect
        utm={`utm_source=website&utm_medium=organic&utm_campaign=essential-${book}`}
      />

      <h2 className="mt-10 text-xl font-semibold">Unitlar</h2>
      <ul
        className="mt-3 divide-y divide-(--app-border) border-y"
        style={{ borderColor: "var(--app-border)" }}
      >
        {units.map(({ unit, words, ready }) => {
          const text = (
            <span className="min-w-0 flex-1">
              <span className="block font-semibold">Unit {unit}</span>
              <span
                className="block text-sm"
                style={{ color: "var(--app-text-soft)" }}
              >
                <span lang="en">{words.join(", ")}</span>…
              </span>
            </span>
          );
          return (
            <li key={unit}>
              {ready ? (
                <Link
                  href={`/essential/${book}/${unit}/`}
                  className="flex min-h-14 items-center gap-3 py-3 transition hover:text-accent"
                >
                  {text}
                  <ChevronRight
                    className="size-5 shrink-0 text-accent"
                    aria-hidden
                  />
                </Link>
              ) : (
                <div className="flex min-h-14 items-center gap-3 py-3">
                  {text}
                  <span
                    className="shrink-0 text-xs"
                    style={{ color: "var(--app-text-soft)" }}
                  >
                    Ilovada bor
                  </span>
                </div>
              )}
            </li>
          );
        })}
      </ul>

      <nav className="mt-10" aria-label="Boshqa kitoblar">
        <h2 className="text-xl font-semibold">Boshqa kitoblar</h2>
        <ul className="mt-3 flex flex-wrap gap-2">
          {BOOKS.filter((b) => `${b}` !== book).map((b) => (
            <li key={b}>
              <Link
                href={`/essential/${b}/`}
                className="inline-flex min-h-11 items-center rounded-xl border px-4 font-semibold transition hover:border-brand"
                style={{ borderColor: "var(--app-border)" }}
              >
                Essential {b}
              </Link>
            </li>
          ))}
        </ul>
      </nav>

      <EssentialFooter note="Mustaqil loyiha, kitob nashriyoti bilan bog'liq emas." />
    </main>
  );
}
