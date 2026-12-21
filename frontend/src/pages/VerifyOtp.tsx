import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { api } from "../services";
import { homeFor, useAuth } from "../auth/AuthContext";
import type { LoginType } from "../types";

/** Second step of login: the user enters the OTP that was emailed to them. */
function VerifyOtp() {
  const navigate = useNavigate();
  const { signIn } = useAuth();

  const pending: { email: string; userType: LoginType } | null = (() => {
    try {
      return JSON.parse(sessionStorage.getItem("plaPendingLogin") || "null");
    } catch {
      return null;
    }
  })();

  const [otp, setOtp] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleVerify = async () => {
    if (!pending) return navigate("/register", { replace: true });
    if (!/^\d{6}$/.test(otp)) return setError("Please enter a valid 6-digit OTP.");

    setLoading(true);
    try {
      const user = await api.verifyOtp(pending.email, otp, pending.userType);
      sessionStorage.removeItem("plaPendingLogin");
      signIn(user);
      navigate(homeFor(user.role), { replace: true });
    } catch (e) {
      setError(e instanceof Error ? e.message : "Verification failed.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>Verify Your Email</h1>
        <p>Enter the OTP sent to <strong>{pending?.email}</strong></p>

        <input
          type="text"
          inputMode="numeric"
          maxLength={6}
          placeholder="Enter 6-digit OTP"
          value={otp}
          onChange={(e) => setOtp(e.target.value.replace(/\D/g, ""))}
        />

        {error && <p className="error-message">{error}</p>}

        <button className="primary-button" onClick={handleVerify} disabled={loading}>
          {loading ? "Verifying…" : "Verify OTP"}
        </button>
        <button className="secondary-button" onClick={() => navigate("/register")}>Back</button>
      </div>
    </div>
  );
}

export default VerifyOtp;
