import { useEffect } from "react";
import type { ReactNode } from "react";
import { X } from "lucide-react";

export default function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    document.addEventListener("keydown", onKey);
    const prev = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      document.removeEventListener("keydown", onKey);
      document.body.style.overflow = prev;
    };
  }, [onClose]);

  return (
    <div className="pl-modal-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className="pl-modal" role="dialog" aria-modal="true" aria-label={title}>
        <div className="pl-modal-head">
          <h2>{title}</h2>
          <button type="button" className="pl-icon-btn neutral" aria-label="Close" onClick={onClose}><X size={20} /></button>
        </div>
        <div className="pl-modal-body">{children}</div>
      </div>
    </div>
  );
}
