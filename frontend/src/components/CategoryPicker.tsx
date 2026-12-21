import { useMemo, useState } from "react";
import { Search } from "lucide-react";
import { CATEGORY_CLASSES } from "../data/categories";

interface Props {
  selected: Set<string>;
  onToggle: (code: string) => void;
  onClear: () => void;
}

/** Searchable, class-filterable list of every competition item with checkboxes. */
export default function CategoryPicker({ selected, onToggle, onClear }: Props) {
  const [search, setSearch] = useState("");
  const [classFilter, setClassFilter] = useState("ALL");

  const visibleClasses = useMemo(() => {
    const q = search.trim().toLowerCase();
    return CATEGORY_CLASSES
      .filter((c) => classFilter === "ALL" || c.letter === classFilter)
      .map((c) => ({
        ...c,
        items: c.items.filter(
          (i) => !q || i.label.toLowerCase().includes(q) || i.code.toLowerCase().includes(q) || c.title.toLowerCase().includes(q)
        ),
      }))
      .filter((c) => c.items.length > 0);
  }, [search, classFilter]);

  return (
    <>
      <p className="pl-selected">{selected.size} selected</p>

      <div className="pl-filters">
        <div className="pl-search">
          <Search size={17} />
          <input placeholder="Search roses, bonsai, orchids…" value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
        <select value={classFilter} onChange={(e) => setClassFilter(e.target.value)} aria-label="Filter by class">
          <option value="ALL">All classes</option>
          {CATEGORY_CLASSES.map((c) => <option key={c.letter} value={c.letter}>Class {c.letter} · {c.title}</option>)}
        </select>
        <button type="button" className="pl-btn ghost" onClick={onClear} disabled={selected.size === 0}>Clear selection</button>
      </div>

      <div className="pl-classes">
        {visibleClasses.map((c) => (
          <section className="pl-class" key={c.letter}>
            <header>
              <h3>Class {c.letter} · {c.title}</h3>
              <span>{c.items.length} items</span>
            </header>
            {c.items.map((i) => (
              <label className={`pl-item ${selected.has(i.code) ? "on" : ""}`} key={i.code}>
                <input type="checkbox" checked={selected.has(i.code)} onChange={() => onToggle(i.code)} />
                <span className="code">{i.code.replace("/", " / ")}</span>
                <span className="label">{i.label}</span>
              </label>
            ))}
          </section>
        ))}
        {visibleClasses.length === 0 && <p className="pl-muted">No categories match your search.</p>}
      </div>
    </>
  );
}
