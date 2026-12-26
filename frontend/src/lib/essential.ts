import books from "@/content/essential/books.json";
import units from "@/content/essential/units.json";

/**
 * Unit sahifalarining so'zlari. Tarjima ilova bazasidan, misol gaplari esa
 * o'zimizniki: kitobning gaplari, ta'riflari va hikoyalari saytga qo'yilmaydi.
 */
export interface Word {
  en: string;
  type: string;
  ipa: string;
  uz: string;
  example: string;
  exampleUz: string;
}

export interface Unit {
  book: number;
  unit: number;
  words: Word[];
}

/** Seriyadagi kitoblar. Har birida 30 ta unit, unitda 20 ta so'z. */
export const BOOKS = [1, 2, 3, 4, 5, 6] as const;

export const UNITS: Unit[] = units;

/** Har kitobning 30 ta unitidagi birinchi 4 ta so'z, kitob sahifasi uchun. */
export function bookUnits(book: number) {
  return books[book - 1].map((words, i) => ({
    unit: i + 1,
    words,
    /** Sahifasi tayyor bo'lsa, havola qo'yiladi. */
    ready: UNITS.some((u) => u.book === book && u.unit === i + 1),
  }));
}

export function findUnit(book: string, unit: string): Unit | undefined {
  return UNITS.find((u) => `${u.book}` === book && `${u.unit}` === unit);
}
