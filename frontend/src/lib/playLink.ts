import { ANDROID } from "@/lib/config";

/**
 * Sahifa manzilidagi utm_* belgilarini Play Store'ning `referrer`
 * parametriga o'tkazadi: qaysi kanal install berayotgani shunda ko'rinadi.
 */
export function playLink(search: string, android: boolean): string {
  const utm = new URLSearchParams();
  new URLSearchParams(search).forEach((value, key) => {
    if (key.startsWith("utm_") && value) utm.set(key, value);
  });

  const query = utm.size
    ? `&referrer=${encodeURIComponent(utm.toString())}`
    : "";
  const webUrl = `${ANDROID.playStoreUrl}${query}`;
  if (!android) return webUrl;

  // Do'kon ochilmasa (masalan, ilova ichidagi brauzerda), oddiy Play sahifasi
  const fallback = encodeURIComponent(webUrl);
  return `intent://details?id=${ANDROID.packageName}${query}#Intent;scheme=market;package=com.android.vending;S.browser_fallback_url=${fallback};end`;
}
