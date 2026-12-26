import type { MetadataRoute } from "next";

import { SITE } from "@/lib/config";
import { BOOKS, UNITS } from "@/lib/essential";

export const dynamic = "force-static";

export default function sitemap(): MetadataRoute.Sitemap {
  const now = new Date();
  return [
    {
      url: `${SITE.url}/`,
      lastModified: now,
      changeFrequency: "monthly",
      priority: 1,
    },
    {
      url: `${SITE.url}/download/`,
      lastModified: now,
      changeFrequency: "monthly",
      priority: 0.8,
    },
    {
      url: `${SITE.url}/privacy/`,
      lastModified: new Date("2026-12-26"),
      changeFrequency: "yearly",
      priority: 0.2,
    },
    ...BOOKS.map((book) => ({
      url: `${SITE.url}/essential/${book}/`,
      lastModified: now,
      changeFrequency: "monthly" as const,
      priority: 0.7,
    })),
    ...UNITS.map(({ book, unit }) => ({
      url: `${SITE.url}/essential/${book}/${unit}/`,
      lastModified: now,
      changeFrequency: "monthly" as const,
      priority: 0.7,
    })),
  ];
}
