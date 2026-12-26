import Link from "next/link";

import { APP, SITE } from "@/lib/config";

/** Kitob va unit sahifalarining pastki qismi. */
export function EssentialFooter({ note }: { note: string }) {
  return (
    <footer
      className="mt-12 border-t pt-6 text-center text-xs leading-relaxed"
      style={{
        borderColor: "var(--app-border)",
        color: "var(--app-text-soft)",
      }}
    >
      <p>{note}</p>
      <p className="mt-1">
        {SITE.name} · {APP.developer} ·{" "}
        <Link href="/privacy/" className="underline underline-offset-2">
          Maxfiylik siyosati
        </Link>
      </p>
    </footer>
  );
}
