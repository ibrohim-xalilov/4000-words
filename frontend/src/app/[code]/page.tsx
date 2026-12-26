import type { Metadata } from "next";

import { AppLinkFallback } from "@/components/AppLinkFallback";
import { SHORT_LINKS } from "@/lib/shortLinks";

export const dynamicParams = false;

export function generateStaticParams() {
  return Object.keys(SHORT_LINKS).map((code) => ({ code }));
}

export const metadata: Metadata = {
  title: "Ilovani yuklab olish",
  robots: { index: false, follow: true },
  alternates: { canonical: "/download/" },
};

export default async function ShortLinkPage({
  params,
}: {
  params: Promise<{ code: string }>;
}) {
  const { code } = await params;
  return (
    <AppLinkFallback
      title="4000 Words ilovasi"
      description="Google Play sahifasiga yo'naltirilmoqda…"
      utm={SHORT_LINKS[code]}
      auto
    />
  );
}
