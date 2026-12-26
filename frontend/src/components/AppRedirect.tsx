"use client";

import { useEffect, useSyncExternalStore } from "react";

import { playLink } from "@/lib/playLink";

/** Statik HTML va brauzer farqini hydration'ga zarar bermay aniqlash. */
const noSubscribe = () => () => {};

function currentPlayLink(utm?: string) {
  return playLink(
    utm ?? window.location.search,
    /android/i.test(navigator.userAgent),
  );
}

/**
 * AppLinks fallback. Bu manzillar Android ilovada ochilishi kerak; ilova
 * o'rnatilmagan bo'lsa brauzer shu sahifani ko'rsatadi va Google Play'ga
 * yo'naltiradi.
 */
export function AppRedirect({
  auto = false,
  utm,
}: {
  auto?: boolean;
  /** Berilsa, manzildagi utm_* o'rniga shu ishlatiladi. */
  utm?: string;
}) {
  // Statik HTML Play Store havolasi bilan chiqadi; Android'da hydration'dan
  // keyin market intent'iga almashadi, utm_* belgilari ham shunda qo'shiladi.
  const href = useSyncExternalStore(
    noSubscribe,
    () => currentPlayLink(utm),
    () => playLink(utm ?? "", false),
  );

  useEffect(() => {
    if (!auto) return;
    window.location.href = currentPlayLink(utm);
  }, [auto, utm]);

  return (
    <a
      href={href}
      className="mt-8 inline-block w-full rounded-2xl bg-brand px-6 py-4 text-center text-lg font-semibold text-white transition hover:bg-brand-dark"
    >
      Google Play'da ochish
    </a>
  );
}
