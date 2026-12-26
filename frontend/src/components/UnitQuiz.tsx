"use client";

import { useState } from "react";

import type { Word } from "@/lib/essential";

const QUESTIONS = 5;
const OPTIONS = 4;

interface Question {
  word: Word;
  options: string[];
}

function shuffle<T>(items: readonly T[]): T[] {
  const result = [...items];
  for (let i = result.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [result[i], result[j]] = [result[j], result[i]];
  }
  return result;
}

function makeQuestions(words: Word[]): Question[] {
  return shuffle(words)
    .slice(0, QUESTIONS)
    .map((word) => {
      const wrong = shuffle(words.filter((w) => w.uz !== word.uz))
        .slice(0, OPTIONS - 1)
        .map((w) => w.uz);
      return { word, options: shuffle([word.uz, ...wrong]) };
    });
}

/** Unit so'zlaridan 5 ta savollik test. Savollar bosilgandan keyin tuziladi. */
export function UnitQuiz({ words }: { words: Word[] }) {
  const [questions, setQuestions] = useState<Question[]>([]);
  const [index, setIndex] = useState(0);
  const [picked, setPicked] = useState<string | null>(null);
  const [score, setScore] = useState(0);

  function start() {
    setQuestions(makeQuestions(words));
    setIndex(0);
    setPicked(null);
    setScore(0);
  }

  const button =
    "min-h-12 w-full rounded-xl px-4 py-3 font-semibold transition";
  const primary = `${button} bg-brand-dark text-white`;

  if (questions.length === 0) {
    return (
      <>
        <p className="mb-4">
          {QUESTIONS} ta savol. Nechtasini topasiz?
        </p>
        <button type="button" onClick={start} className={primary}>
          Testni boshlash
        </button>
      </>
    );
  }

  if (index === questions.length) {
    return (
      <div aria-live="polite">
        <p className="mb-4 text-lg font-semibold">
          {questions.length} tadan {score} tasini topdingiz
          {score === questions.length ? " 🎉" : ""}
        </p>
        <button type="button" onClick={start} className={primary}>
          Yana bir marta
        </button>
      </div>
    );
  }

  const { word, options } = questions[index];

  function pick(option: string) {
    if (picked) return;
    setPicked(option);
    if (option === word.uz) setScore(score + 1);
  }

  return (
    <div aria-live="polite">
      <p className="text-sm" style={{ color: "var(--app-text-soft)" }}>
        {index + 1} / {questions.length}
      </p>
      <p className="mt-1 text-2xl font-bold" lang="en">
        {word.en}
      </p>
      <div className="mt-4 space-y-2">
        {options.map((option) => {
          const right = picked !== null && option === word.uz;
          const wrong = picked === option && !right;
          return (
            <button
              key={option}
              type="button"
              onClick={() => pick(option)}
              aria-disabled={picked !== null}
              className="min-h-12 w-full rounded-xl border px-4 py-3 text-left font-medium"
              style={{
                background: right
                  ? "var(--color-brand-dark)"
                  : wrong
                    ? "#c62828"
                    : "var(--app-background)",
                borderColor: right || wrong ? "transparent" : "var(--app-border)",
                color: right || wrong ? "#ffffff" : undefined,
              }}
            >
              {right ? "✓ " : wrong ? "✕ " : ""}
              {option}
            </button>
          );
        })}
      </div>
      <button
        type="button"
        onClick={() => {
          setIndex(index + 1);
          setPicked(null);
        }}
        className={`${primary} mt-4 ${picked ? "" : "invisible"}`}
      >
        {index + 1 === questions.length ? "Natijani ko'rish" : "Keyingisi"}
      </button>
    </div>
  );
}
