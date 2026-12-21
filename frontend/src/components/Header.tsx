import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Leaf, Menu, X, Sprout, LogOut } from "lucide-react";
import { homeFor, useAuth } from "../auth/AuthContext";

const links: [string, string][] = [
  ["Home", "/"],
  ["About Us", "/#about"],
  ["Flower Exhibition", "/flower-exhibition"],
  ["Contact", "/#contact"],
];

export default function Header() {
  const [open, setOpen] = useState(false);
  const { user, signOut } = useAuth();
  const navigate = useNavigate();
  const close = () => setOpen(false);

  const dashLabel = user?.role === "ADMIN" ? "Admin dashboard" : user?.role === "JUDGE" ? "Judge dashboard" : "My registration";

  const logout = () => {
    signOut();
    close();
    navigate("/", { replace: true });
  };

  return (
    <header className="header">
      <div className="nav">
        <Link to="/" className="brand" onClick={close}>
          <span className="brand-icon"><Leaf /></span>
          <span><b>PLANT LOVERS</b><small>ASSOCIATION</small></span>
        </Link>

        <nav className="desktop">
          {links.map(([label, to]) => <Link key={label} to={to}>{label}</Link>)}
          {user ? (
            <>
              <Link to={homeFor(user.role)}>{dashLabel}</Link>
              <button className="nav-link-btn" onClick={logout}><LogOut size={15} /> Logout</button>
            </>
          ) : (
            <Link to="/register">Login</Link>
          )}
          <Link className="nav-cta" to="/flower-exhibition">Explore events <Sprout size={16} /></Link>
        </nav>

        <button className="menu-button" aria-label="Toggle navigation" aria-expanded={open} onClick={() => setOpen(!open)}>
          {open ? <X /> : <Menu />}
        </button>
      </div>

      {open && (
        <nav className="mobile">
          {links.map(([label, to]) => <Link key={label} to={to} onClick={close}>{label}</Link>)}
          {user ? (
            <>
              <Link to={homeFor(user.role)} onClick={close}>{dashLabel}</Link>
              <a href="#logout" onClick={(e) => { e.preventDefault(); logout(); }}>Logout</a>
            </>
          ) : (
            <Link to="/register" onClick={close}>Login</Link>
          )}
          <Link className="nav-cta" to="/flower-exhibition" onClick={close}>Explore events</Link>
        </nav>
      )}
    </header>
  );
}
