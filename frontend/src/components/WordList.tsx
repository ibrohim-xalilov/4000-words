"use client";

import { Eye, EyeOff, Volume2 } from "lucide-react";
import { useState } from "react";

import type { Word } from "@/lib/essential";

/** Talaffuz brauzerning o'z ovozi bilan o'qiladi, audio fayl yuklanmaydi. */
function speak(text: string) {
  const synth = window.speechSynthesis;
  if (!synth) return;
  synth.cancel();
  const utterance = new SpeechSynthesisUtterance(text);
  utterance.lang = "en-US";
  const voice = synth
    .getVoices()
    .find((v) => v.lang.replace("_", "-") === "en-US");
  if (voice) utterance.voice = voice;
  utterance.rate = 0.9;
  synth.speak(utterance);
}

export function WordList({ words }: { words: Word[] }) {
  const [hidden, setHidden] = useState(false);
  const [opened, setOpened] = useState<ReadonlySet<string>>(new Set());

  function toggle() {
    setHidden(!hidden);
    setOpened(new Set());
  }

  const ToggleIcon = hidden ? Eye : EyeOff;

  return (
    <>
      <div className="flex items-center justify-between gap-3">
        <h2 className="text-xl font-semibold">{words.length} ta so'z</h2>
        <button
          type="button"
          onClick={toggle}
          className="flex min-h-11 items-center gap-2 rounded-full border px-4 text-sm font-medium"
          style={{ borderColor: "var(--app-border)" }}
        >
          <ToggleIcon className="size-4" aria-hidden />
          {hidden ? "Tarjimani ko'rsatish" : "Tarjimani yashirish"}
        </button>
      </div>

      <ol className="mt-3">
        {words.map((word) => {
          const covered = hidden && !opened.has(word.en);
          return (
            <li
              key={word.en}
              className="flex gap-3 border-t py-4"
              style={{ borderColor: "var(--app-border)" }}
            >
              <button
                type="button"
                onClick={() => speak(word.en)}
                aria-label={`${word.en}: talaffuzini eshitish`}
                className="grid size-11 shrink-0 place-items-center rounded-full"
                style={{ background: "var(--app-surface)" }}
              >
                <Volume2 className="size-5 text-accent" aria-hidden />
              </button>
              <div className="min-w-0 flex-1">
                <p className="flex flex-wrap items-baseline gap-x-2">
                  <strong className="text-lg" lang="en">
                    {word.en}
                  </strong>
                  <span
                    className="text-sm"
                    style={{ color: "var(--app-text-soft)" }}
                  >
                    /{word.ipa}/ · {word.type}
                  </span>
                </p>
                {/* Inglizcha gap eslashga yordam beradi, shuning uchun faqat o'zbekchasi yashirinadi. */}
                <div className="relative">
                  <p className="font-medium">
                    <span className={covered ? "invisible" : undefined}>
                      {word.uz}
                    </span>
                  </p>
                  <p className="mt-2 text-sm leading-snug" lang="en">
                    {word.example}
                  </p>
                  <p
                    className={`text-sm leading-snug ${covered ? "invisible" : ""}`}
                    style={{ color: "var(--app-text-soft)" }}
                  >
                    {word.exampleUz}
                  </p>
                  {covered && (
                    <button
                      type="button"
                      onClick={() => setOpened(new Set(opened).add(word.en))}
                      aria-label={`${word.en}: tarjimasini ko'rsatish`}
                      className="absolute inset-0 flex items-start text-sm"
                      style={{ color: "var(--app-text-soft)" }}
                    >
                      <span
                        className="rounded-md border border-dashed px-3 leading-[1.375rem]"
                        style={{ borderColor: "var(--app-border)" }}
                      >
                        Tarjimasini ko'rish
                      </span>
                    </button>
                  )}
                </div>
              </div>
            </li>
          );
        })}
      </ol>
    </>
  );
}
