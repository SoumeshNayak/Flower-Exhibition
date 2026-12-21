import { useState } from "react";
import type { FormEvent } from "react";
import { api } from "../../services";
import Modal from "../../components/Modal";
import CategoryPicker from "../../components/CategoryPicker";
import { ALL_ITEMS } from "../../data/categories";
import { FEE_PER_ENTRY, calcFee } from "../../config";
import type { ParticipantType, PaymentMethod, Registration } from "../../types";

interface Props {
  registration: Registration;
  onClose: () => void;
  onSaved: (updated: Registration) => void;
}

export default function EditRegistrationModal({ registration: r, onClose, onSaved }: Props) {
  const [participantType, setParticipantType] = useState<ParticipantType>(r.participantType);
  const [name, setName] = useState(r.name);
  const [contactPerson, setContactPerson] = useState(r.contactPerson);
  const [mobile, setMobile] = useState(r.mobile);
  const [telephone, setTelephone] = useState(r.telephone);
  const [address, setAddress] = useState(r.address);
  const [selected, setSelected] = useState<Set<string>>(new Set(r.entryCodes));
  const [payment, setPayment] = useState<PaymentMethod>(r.paymentMethod === "NONE" ? "OFFLINE" : r.paymentMethod);
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  const total = calcFee(participantType, selected.size);
  const removedCount = r.entryCodes.filter((c) => !selected.has(c)).length;

  const toggle = (code: string) =>
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(code)) next.delete(code);
      else next.add(code);
      return next;
    });

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return setError("Name is required.");
    if (!/^\d{10}$/.test(mobile)) return setError("Enter a valid 10-digit mobile number.");
    if (!address.trim()) return setError("Postal address is required.");
    if (selected.size === 0) return setError("Select at least one competition entry.");
    setError("");
    setSaving(true);
    try {
      const updated = await api.updateRegistration(r.id, {
        participantType,
        name: name.trim(),
        contactPerson,
        mobile,
        telephone,
        address,
        entryCodes: ALL_ITEMS.filter((i) => selected.has(i.code)).map((i) => i.code),
        paymentMethod: total > 0 ? payment : "NONE",
      });
      onSaved(updated);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not save the changes.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal title={`Edit registration · ${r.tokenNumber}`} onClose={onClose}>
      <form onSubmit={submit} noValidate className="pl-card-plain">
        <div className="pl-grid">
          <div className="pl-field">
            <label>Token number</label>
            <input value={r.tokenNumber} readOnly className="pl-readonly" />
          </div>
          <div className="pl-field">
            <label>Email address</label>
            <input value={r.email} readOnly className="pl-readonly" />
          </div>
          <div className="pl-field">
            <label htmlFor="e-type">Participant type</label>
            <select id="e-type" value={participantType} onChange={(e) => setParticipantType(e.target.value as ParticipantType)}>
              <option value="INDIVIDUAL">Individual</option>
              <option value="INSTITUTION">Institution &amp; Nursery</option>
            </select>
          </div>
          <div className="pl-field">
            <label htmlFor="e-name">Name of grower / institution *</label>
            <input id="e-name" value={name} onChange={(e) => setName(e.target.value)} />
          </div>
          <div className="pl-field">
            <label htmlFor="e-contact">Contact person &amp; designation</label>
            <input id="e-contact" value={contactPerson} onChange={(e) => setContactPerson(e.target.value)} />
          </div>
          <div className="pl-field">
            <label htmlFor="e-mobile">Mobile number *</label>
            <input id="e-mobile" inputMode="numeric" maxLength={10} value={mobile} onChange={(e) => setMobile(e.target.value.replace(/\D/g, ""))} />
          </div>
          <div className="pl-field">
            <label htmlFor="e-tel">Telephone number</label>
            <input id="e-tel" value={telephone} onChange={(e) => setTelephone(e.target.value)} />
          </div>
          <div className="pl-field pl-span">
            <label htmlFor="e-addr">Postal address *</label>
            <textarea id="e-addr" rows={2} value={address} onChange={(e) => setAddress(e.target.value)} />
          </div>
        </div>

        <h3 className="pl-subtitle small">Competition entries</h3>
        <CategoryPicker selected={selected} onToggle={toggle} onClear={() => setSelected(new Set())} />
        {removedCount > 0 && (
          <p className="pl-note">Removing {removedCount} existing {removedCount === 1 ? "entry" : "entries"} also deletes any marks already given for {removedCount === 1 ? "it" : "them"}.</p>
        )}

        <div className="pl-total">
          <div><b>{selected.size} {selected.size === 1 ? "entry" : "entries"} × ₹{FEE_PER_ENTRY[participantType]}</b><small>Entry fee, recalculated</small></div>
          <strong>Total: ₹{total}</strong>
        </div>

        {total > 0 && (
          <div className="pl-field">
            <label htmlFor="e-pay">Payment method</label>
            <select id="e-pay" value={payment} onChange={(e) => setPayment(e.target.value as PaymentMethod)}>
              <option value="ONLINE">Online payment (Razorpay)</option>
              <option value="OFFLINE">Pay offline at the venue</option>
            </select>
          </div>
        )}

        {error && <p className="pl-error pl-banner">{error}</p>}

        <div className="pl-actions">
          <button type="submit" className="pl-btn primary" disabled={saving}>{saving ? "Saving…" : "Save changes"}</button>
          <button type="button" className="pl-btn ghost" onClick={onClose} disabled={saving}>Cancel</button>
        </div>
      </form>
    </Modal>
  );
}
