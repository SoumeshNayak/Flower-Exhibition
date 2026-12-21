import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { UserRound, Gavel, Mail } from "lucide-react";
import { api } from "../services";
import type { LoginType } from "../types";

/** Login screen (route: /register). Admins can pick either type - the backend decides the role from the email. */
function Registration() {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [userType, setUserType] = useState<LoginType>("Individual");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleContinue = async () => {
    const value = email.trim();
    if (!value) return setError("Please enter your email address.");
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) return setError("Please enter a valid email address.");

    setError("");
    setLoading(true);
    try {
      await api.sendOtp(value, userType);
      sessionStorage.setItem("plaPendingLogin", JSON.stringify({ email: value, userType }));
      navigate("/verify-otp");
    } catch (e) {
      setError(e instanceof Error ? e.message : "Something went wrong. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>Welcome to Flower Exhibition</h1>
        <p>Enter your email to continue.</p>

        <label>Email Address</label>
        <div className="auth-input">
          <Mail size={18} />
          <input
            type="email"
            placeholder="Enter your email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && handleContinue()}
          />
        </div>

        <label>Select User Type</label>
        <div className="user-type-options">
          <button type="button" className={userType === "Individual" ? "selected" : ""} onClick={() => setUserType("Individual")}>
            <UserRound /> Individual
          </button>
          <button type="button" className={userType === "Judge" ? "selected" : ""} onClick={() => setUserType("Judge")}>
            <Gavel /> Judge
          </button>
        </div>

        {error && <p className="error-message">{error}</p>}

        <button className="primary-button" onClick={handleContinue} disabled={loading}>
          {loading ? "Please wait…" : "Send OTP"}
        </button>
      </div>
    </div>
  );
}

export default Registration;
