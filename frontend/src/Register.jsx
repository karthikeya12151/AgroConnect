
import React, { useState } from "react";
import "./Auth.css";

export default function Register({ onNavigate, onRegister }) {
  const [form, setForm] = useState({
    name: "",
    email: "",
    phone: "",
    password: "",
    confirmPassword: "",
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

    if (
      !form.name.trim() ||
      !form.email ||
      !form.phone ||
      !form.password ||
      !form.confirmPassword
    ) {
      setError("Please fill in all required fields.");
      return;
    }

    if (!/^\S+@\S+\.\S+$/.test(form.email)) {
      setError("Please enter a valid email address.");
      return;
    }

    if (!/^[0-9]{10}$/.test(form.phone)) {
      setError("Enter a valid 10-digit mobile number.");
      return;
    }

    if (form.password.length < 8) {
      setError("Password must contain at least 8 characters.");
      return;
    }

    if (!/[A-Z]/.test(form.password) ||
        !/[0-9]/.test(form.password)) {
      setError("Password must contain an uppercase letter and a number.");
      return;
    }

    if (form.password !== form.confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    setLoading(true);
    Promise.resolve(onRegister?.({
      fullName: form.name.trim(),
      email: form.email.trim().toLowerCase(),
      phone: form.phone,
      password: form.password,
      role: form.role
    }))
      .catch((err) => setError(err.message || "Registration failed. Please try again."))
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
          <span className="auth-eyebrow">JOIN OUR AGRICULTURE COMMUNITY</span>
          <h1>Your agricultural journey starts here.</h1>
          <p>
            Create an account to access smart farming tools,
            discover agricultural products and connect
            directly with your community.
          </p>

          <div className="auth-benefits">
            <p>✓ Free farmer and buyer accounts</p>
            <p>✓ Explore the agricultural marketplace</p>
            <p>✓ Access intelligent farming tools</p>
          </div>
        </div>

        <div className="auth-left-footer">
          © 2026 AgroConnect. Agriculture made smarter.
        </div>
      </div>

      <div className="auth-right">
        <div className="auth-form-container register-container">
          <div className="auth-mobile-brand">
            🌱 AgroConnect
          </div>

          <span className="auth-eyebrow">GET STARTED</span>
          <h2>Create your account</h2>
          <p className="auth-description">
            Join AgroConnect and grow with us.
          </p>

          {error && <div className="auth-error">{error}</div>}

          <form onSubmit={handleSubmit}>
            <label>Full name</label>
            <input
              name="name"
              type="text"
              placeholder="Enter your full name"
              value={form.name}
              onChange={handleChange}
              autoComplete="name"
            />

            <label>Email address</label>
            <input
              name="email"
              type="email"
              placeholder="you@example.com"
              value={form.email}
              onChange={handleChange}
              autoComplete="email"
            />

            <label>Mobile number</label>
            <input
              name="phone"
              type="tel"
              placeholder="10-digit mobile number"
              maxLength="10"
              value={form.phone}
              onChange={handleChange}
              autoComplete="tel"
            />

            <label>Choose account type</label>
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

            <label>Password</label>
            <div className="password-wrapper">
              <input
                name="password"
                type={showPassword ? "text" : "password"}
                placeholder="Minimum 8 characters"
                value={form.password}
                onChange={handleChange}
                autoComplete="new-password"
              />
              <button
                type="button"
                className="password-toggle"
                onClick={() => setShowPassword(!showPassword)}
              >
                {showPassword ? "Hide" : "Show"}
              </button>
            </div>

            <label>Confirm password</label>
            <input
              name="confirmPassword"
              type="password"
              placeholder="Re-enter your password"
              value={form.confirmPassword}
              onChange={handleChange}
              autoComplete="new-password"
            />

            <button type="submit" className="auth-submit" disabled={loading}>
              {loading ? "Creating account..." : "Create My Account →"}
            </button>
          </form>

          <p className="auth-switch">
            Already have an account?
            <button onClick={() => onNavigate("login")}>
              Login here
            </button>
          </p>

          <p className="auth-security">
            🔒 Your information is kept secure.
          </p>
        </div>
      </div>
    </div>
  );
}
