
import React, { useState } from "react";
import "./Auth.css";

export default function Login({ onNavigate, onLogin }) {
  const [form, setForm] = useState({
    email: "",
    password: "",
    role: "FARMER"
  });

  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
    setError("");
  };

  const handleSubmit = (e) => {
    e.preventDefault();

    if (!form.email || !form.password) {
      setError("Please enter your email and password.");
      return;
    }

    if (!/^\S+@\S+\.\S+$/.test(form.email)) {
      setError("Please enter a valid email address.");
      return;
    }

    setLoading(true);
    Promise.resolve(onLogin?.({ email: form.email, password: form.password }))
      .catch((err) => setError(err.message || "Login failed. Please check your credentials."))
      .finally(() => setLoading(false));
  };

  return (
    <div className="auth-page">
      <div className="auth-left">
        <div className="auth-brand">
          <span className="auth-logo">🌱</span>
          <span>AgroConnect</span>
        </div>

        <div className="auth-hero">
          <span className="auth-eyebrow">SMART AGRICULTURE PLATFORM</span>
          <h1>Growing together for a better tomorrow.</h1>
          <p>
            Connect with farmers, discover fresh crops,
            make smarter agricultural decisions and
            grow your business with AgroConnect.
          </p>
          <div className="auth-benefits">
            <p>✓ Smart crop recommendations</p>
            <p>✓ Direct farmer-to-buyer marketplace</p>
            <p>✓ AI-powered agricultural assistance</p>
          </div>
        </div>

        <div className="auth-left-footer">
          © 2026 AgroConnect. Agriculture made smarter.
        </div>
      </div>

      <div className="auth-right">
        <div className="auth-form-container">
          <div className="auth-mobile-brand">
            🌱 AgroConnect
          </div>

          <span className="auth-eyebrow">WELCOME BACK</span>
          <h2>Login to your account</h2>
          <p className="auth-description">
            Enter your credentials to continue your journey.
          </p>

          {error && <div className="auth-error">{error}</div>}

          <form onSubmit={handleSubmit}>
            <label>Email address</label>
            <input
              type="email"
              name="email"
              placeholder="you@example.com"
              value={form.email}
              onChange={handleChange}
              autoComplete="email"
            />

            <label>Password</label>
            <div className="password-wrapper">
              <input
                type={showPassword ? "text" : "password"}
                name="password"
                placeholder="Enter your password"
                value={form.password}
                onChange={handleChange}
                autoComplete="current-password"
              />
              <button
                type="button"
                className="password-toggle"
                onClick={() => setShowPassword(!showPassword)}
              >
                {showPassword ? "Hide" : "Show"}
              </button>
            </div>

            <label>I am logging in as</label>
            <div className="role-selector">
              <button
                type="button"
                className={form.role === "FARMER" ? "role-option active" : "role-option"}
                onClick={() => setForm({ ...form, role: "FARMER" })}
              >
                🌾 Farmer
              </button>

              <button
                type="button"
                className={form.role === "BUYER" ? "role-option active" : "role-option"}
                onClick={() => setForm({ ...form, role: "BUYER" })}
              >
                🛒 Buyer
              </button>
            </div>

            <button type="submit" className="auth-submit" disabled={loading}>
              {loading ? "Signing in..." : "Login to AgroConnect →"}
            </button>
          </form>

          <p className="auth-switch">
            Don't have an account?
            <button onClick={() => onNavigate("register")}>
              Create account
            </button>
          </p>

          <p className="auth-security">
            🔒 Your account information is protected.
          </p>
        </div>
      </div>
    </div>
  );
}
