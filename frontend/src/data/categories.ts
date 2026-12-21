export interface CategoryItem {
  code: string; // "B/a" or "A/-" when a class has a single item
  label: string;
}
export interface CategoryClass {
  letter: string;
  title: string;
  items: CategoryItem[];
}

const make = (letter: string, title: string, labels: string | string[]): CategoryClass => ({
  letter,
  title,
  items:
    typeof labels === "string"
      ? [{ code: `${letter}/-`, label: labels }]
      : labels.map((label, i) => ({
          code: `${letter}/${String.fromCharCode(97 + i)}`,
          label,
        })),
});

export const CATEGORY_CLASSES: CategoryClass[] = [
  make("A", "Special Titles", "Queen of the Show"),
  make("B", "Cut Rose – Hybrid Tea", [
    "Red and near Red Colours",
    "White and near White colours",
    "Yellow and near Yellow colours",
    "Any 3 different Striped Roses",
    "1 each of different colours",
    "1 each of different varieties with name tags",
  ]),
  make("C", "Cut Rose – Floribunda", "Cut Rose - Floribunda"),
  make("D", "Cut Rose – Miniature", "Cut Rose - Miniature"),
  make("E", "Cut Polyhouse Rose", ["Jumelia", "Soliere", "Top Secret", "Revival", "Naranga", "Hot Shot"]),
  make("F", "Potted Hybrid Tea Rose", "Potted Hybrid Tea Rose"),
  make("G", "Potted Floribunda Rose", "Potted Floribunda Rose"),
  make("H", "Potted Miniature / Polyantha Rose", "Potted Miniature / Polyantha Rose"),
  make("I", "Cut Flowers", [
    "Chrysanthemum Large", "Chrysanthemum Small", "Dahlia Large", "Dahlia Small",
    "Marigold Large", "Marigold Small", "Gerbera", "Zinnia", "Aster", "Lilium",
    "Gladioli", "Anthurium", "Salvia", "Antirrhinum",
  ]),
  make("J", "Potted Flowers", [
    "Gerbera", "Zinnia", "Aster", "Impatiens", "Calendula", "Petunia", "Dianthus",
    "Gladioli", "Anthurium", "Lilium", "Chrysanthemum – Large", "Chrysanthemum – Small",
    "Dahlia – Large", "Dahlia – Small", "Marigold – Large", "Marigold – Small",
    "Poinsettia", "Bougainvillea", "Adenium",
  ]),
  make("K", "Foliage Plants", [
    "Ferns", "Dieffenbachia / Aglaonema", "Palms", "Philodendron / Monstera",
    "Dracaena", "Mixed varieties other than a–e",
  ]),
  make("L", "Display of Potted Plants", ["Flowering Plants only", "Foliage Plants only"]),
  make("M", "Display of Mixed Potted Plants", ["Minimum 100 pots"]),
  make("N", "Special Plant Collections", ["Bonsai", "Orchids", "Succulents"]),
  make("O", "Flower Arrangement", ["Flower Arrangement – Junior", "Flower Arrangement – Open"]),
  make("P", "Miniature Garden", "Miniature Garden"),
];

export const ALL_ITEMS = CATEGORY_CLASSES.flatMap((c) =>
  c.items.map((i) => ({ ...i, classLetter: c.letter, classTitle: c.title }))
);

export const ITEM_BY_CODE = new Map(ALL_ITEMS.map((i) => [i.code, i]));

export const classLetterOf = (code: string) => code.split("/")[0];
export const classByLetter = (letter: string) =>
  CATEGORY_CLASSES.find((c) => c.letter === letter);

/** All item codes belonging to the given class letters. */
export const codesOfClasses = (letters: string[]) =>
  CATEGORY_CLASSES.filter((c) => letters.includes(c.letter)).flatMap((c) => c.items.map((i) => i.code));

/** Class letters that have at least one of the given codes. */
export const classLettersOf = (codes: string[]) =>
  CATEGORY_CLASSES.filter((c) => c.items.some((i) => codes.includes(i.code))).map((c) => c.letter);

/** Short labels for chips: "Class B" when the whole class is assigned, otherwise "Class B: a, b". */
export function summarizeAssignment(codes: string[]): { key: string; label: string; full: boolean }[] {
  return CATEGORY_CLASSES.flatMap((c) => {
    const mine = c.items.filter((i) => codes.includes(i.code));
    if (mine.length === 0) return [];
    const full = mine.length === c.items.length;
    return [{
      key: c.letter,
      full,
      label: full ? `Class ${c.letter}` : `Class ${c.letter}: ${mine.map((i) => i.code.split("/")[1]).join(", ")}`,
    }];
  });
}
