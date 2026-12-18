
import { useEffect, useState } from "react";
import {
  loginUser,
  registerUser,
  getProducts,
  createProduct,
  getMyProducts,
  createOrder,
  getMyOrders,
  getReceivedOrders,
  updateOrderStatus,
  updateProduct,
  deleteProduct,
} from "./api.js";
import "./App.css";

const emptyListing = {
  productName: "",
  description: "",
  category: "Vegetables",
  quantity: "",
  unit: "kg",
  pricePerUnit: "",
  location: "",
};

const categories = [
  "Vegetables",
  "Fruits",
  "Grains",
  "Pulses",
  "Seeds",
  "Other",
];

const formatPrice = (price) =>
  Number(price || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  });

const getErrorMessage = (error) =>
  error.response?.data?.message ||
  error.response?.data?.error ||
  error.message ||
  "Something went wrong. Please try again.";

const getList = (response) => {
  const data = response.data;

  if (Array.isArray(data)) return data;
  if (Array.isArray(data.content)) return data.content;
  if (Array.isArray(data.data)) return data.data;

  return [];
};

function App() {
  const [user, setUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem("agroconnect_user")) || null;
    } catch {
      return null;
    }
  });

  const [authMode, setAuthMode] = useState("login");

  const saveSession = (data) => {
    if (!data.token) {
      throw new Error("Authentication token was not returned.");
    }

    const account = {
      id: data.id,
      fullName: data.fullName,
      email: data.email,
      role: data.role,
    };

    localStorage.setItem("agroconnect_token", data.token);
    localStorage.setItem("agroconnect_user", JSON.stringify(account));

    setUser(account);
  };

  const logout = () => {
    localStorage.removeItem("agroconnect_token");
    localStorage.removeItem("agroconnect_user");
    setUser(null);
  };

  if (!user) {
    return (
      <AuthScreen
        mode={authMode}
        setMode={setAuthMode}
        onSuccess={saveSession}
      />
    );
  }

  return <Dashboard user={user} onLogout={logout} />;
}

function AuthScreen({ mode, setMode, onSuccess }) {
  const [form, setForm] = useState({
    fullName: "",
    email: "",
    phone: "",
    password: "",
    role: "FARMER",
  });

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const isRegister = mode === "register";

  const handleChange = (e) => {
    setForm({
      ...form,
      [e.target.name]: e.target.value,
    });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
      let response;

      if (isRegister) {
        response = await registerUser({
          fullName: form.fullName.trim(),
          email: form.email.trim().toLowerCase(),
          phone: form.phone.trim(),
          password: form.password,
          role: form.role,
        });
      } else {
        response = await loginUser({
          email: form.email.trim().toLowerCase(),
          password: form.password,
        });
      }

      onSuccess(response.data);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <div className="brand">
          <span className="brand-icon">🌱</span>
          <h1>AgroConnect</h1>
        </div>

        <p className="subtitle">
          Connecting farmers directly with buyers
        </p>

        <h2>{isRegister ? "Create Account" : "Welcome Back"}</h2>

        <form onSubmit={handleSubmit}>
          {isRegister && (
            <>
              <label>Full Name</label>
              <input
                name="fullName"
                value={form.fullName}
                onChange={handleChange}
                placeholder="Enter your full name"
                required
                maxLength={100}
              />

              <label>Phone Number</label>
              <input
                name="phone"
                value={form.phone}
                onChange={handleChange}
                placeholder="10-digit mobile number"
                required
                pattern="[+]?[0-9]{10,15}"
              />

              <label>Account Type</label>
              <select
                name="role"
                value={form.role}
                onChange={handleChange}
              >
                <option value="FARMER">Farmer</option>
                <option value="BUYER">Buyer</option>
              </select>
            </>
          )}

          <label>Email</label>
          <input
            name="email"
            type="email"
            value={form.email}
            onChange={handleChange}
            placeholder="Enter your email"
            required
          />

          <label>Password</label>
          <input
            name="password"
            type="password"
            value={form.password}
            onChange={handleChange}
            placeholder="Enter your password"
            required
            minLength={8}
          />

          {error && <p className="error-message">{error}</p>}

          <button className="primary-button full-width" disabled={loading}>
            {loading
              ? "Please wait..."
              : isRegister
              ? "Create Account"
              : "Login"}
          </button>
        </form>

        <p className="auth-switch">
          {isRegister
            ? "Already have an account?"
            : "Don't have an account?"}{" "}
          <button
            className="text-button"
            onClick={() => {
              setMode(isRegister ? "login" : "register");
              setError("");
            }}
          >
            {isRegister ? "Login" : "Register"}
          </button>
        </p>
      </div>
    </div>
  );
}

function Dashboard({ user, onLogout }) {
  const [page, setPage] = useState("Dashboard");
  const [products, setProducts] = useState([]);
  const [orders, setOrders] = useState([]);
  const [listing, setListing] = useState(emptyListing);
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState("All");
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [notification, setNotification] = useState("");
  const [error, setError] = useState("");

  const isFarmer = user.role === "FARMER";
  const isBuyer = user.role === "BUYER";
  const isAdmin = user.role === "ADMIN";

  const navigation = [
    "Dashboard",
    "Marketplace",
    ...(isFarmer ? ["Sell Harvest", "My Products", "Received Orders"] : []),
    ...(isBuyer ? ["My Orders"] : []),
    ...(isAdmin ? ["Admin"] : []),
  ];

  const showNotification = (message) => {
    setNotification(message);
  };

  const loadProducts = async () => {
    try {
      setError("");

      const response = isFarmer
        ? await getMyProducts()
        : await getProducts();

      setProducts(getList(response));
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const loadOrders = async () => {
    try {
      setError("");

      const response = isFarmer
        ? await getReceivedOrders()
        : await getMyOrders();

      setOrders(getList(response));
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const refreshData = async () => {
    setLoading(true);

    try {
      await loadProducts();

      if (isFarmer || isBuyer) {
        await loadOrders();
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    refreshData();
  }, [user.role]);

  const filteredProducts = products.filter((product) => {
    const matchesSearch =
      product.productName?.toLowerCase().includes(search.toLowerCase()) ||
      product.location?.toLowerCase().includes(search.toLowerCase()) ||
      product.farmerName?.toLowerCase().includes(search.toLowerCase());

    const matchesCategory =
      category === "All" ||
      product.category?.toLowerCase() === category.toLowerCase();

    return matchesSearch && matchesCategory;
  });

  const handleListingChange = (e) => {
    setListing({
      ...listing,
      [e.target.name]: e.target.value,
    });
  };

  const handleCreateProduct = async (e) => {
    e.preventDefault();

    if (!isFarmer) {
      showNotification("Only farmers can list products.");
      return;
    }

    setSubmitting(true);
    setError("");

    try {
      await createProduct({
        productName: listing.productName.trim(),
        description: listing.description.trim(),
        category: listing.category,
        quantity: Number(listing.quantity),
        unit: listing.unit,
        pricePerUnit: Number(listing.pricePerUnit),
        location: listing.location.trim(),
      });

      setListing(emptyListing);
      showNotification("Harvest listed successfully!");
      setPage("My Products");

      await loadProducts();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handlePlaceOrder = async (product) => {
    if (!isBuyer) {
      showNotification("Only buyer accounts can place orders.");
      return;
    }

    const quantityText = window.prompt(
      `Available: ${product.quantity} ${product.unit}\nEnter order quantity:`
    );

    if (quantityText === null) return;

    const quantity = Number(quantityText);

    if (!Number.isFinite(quantity) || quantity <= 0) {
      showNotification("Please enter a valid quantity.");
      return;
    }

    if (quantity > product.quantity) {
      showNotification("Requested quantity exceeds available stock.");
      return;
    }

    const deliveryAddress = window.prompt("Enter delivery address:");

    if (!deliveryAddress?.trim()) {
      showNotification("Delivery address is required.");
      return;
    }

    setSubmitting(true);

    try {
      await createOrder({
        productId: product.id,
        quantity,
        deliveryAddress: deliveryAddress.trim(),
      });

      showNotification("Order placed successfully!");

      await loadProducts();
      await loadOrders();
    } catch (err) {
      showNotification(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handleStatusUpdate = async (orderId, status) => {
    setSubmitting(true);

    try {
      await updateOrderStatus(orderId, status);

      showNotification(`Order status updated to ${status}.`);

      await loadOrders();
      await loadProducts();
    } catch (err) {
      showNotification(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteProduct = async (product) => {
    const confirmed = window.confirm(
      `Delete ${product.productName} from your listings?`
    );

    if (!confirmed) return;

    try {
      await deleteProduct(product.id);
      showNotification("Product deleted.");
      await loadProducts();
    } catch (err) {
      showNotification(getErrorMessage(err));
    }
  };

  const handleEditProduct = async (product) => {
    const newPrice = window.prompt(
      "Enter updated price per unit:",
      String(product.pricePerUnit)
    );

    if (newPrice === null) return;

    const price = Number(newPrice);

    if (!Number.isFinite(price) || price <= 0) {
      showNotification("Please enter a valid price.");
      return;
    }

    const newQuantity = window.prompt(
      "Enter updated available quantity:",
      String(product.quantity)
    );

    if (newQuantity === null) return;

    const quantity = Number(newQuantity);

    if (!Number.isFinite(quantity) || quantity < 0) {
      showNotification("Please enter a valid quantity.");
      return;
    }

    try {
      await updateProduct(product.id, {
        productName: product.productName,
        description: product.description || "",
        category: product.category,
        quantity,
        unit: product.unit,
        pricePerUnit: price,
        location: product.location,
      });

      showNotification("Product updated.");
      await loadProducts();
    } catch (err) {
      showNotification(getErrorMessage(err));
    }
  };

  const getStatusActions = (order) => {
    if (isBuyer && order.status === "PENDING") {
      return [
        {
          label: "Cancel Order",
          status: "CANCELLED",
          danger: true,
        },
      ];
    }

    if (!isFarmer) return [];

    switch (order.status) {
      case "PENDING":
        return [
          { label: "Confirm", status: "CONFIRMED" },
          { label: "Reject", status: "REJECTED", danger: true },
        ];

      case "CONFIRMED":
        return [{ label: "Start Processing", status: "PROCESSING" }];

      case "PROCESSING":
        return [{ label: "Mark Shipped", status: "SHIPPED" }];

      case "SHIPPED":
        return [{ label: "Mark Delivered", status: "DELIVERED" }];

      default:
        return [];
    }
  };

  const renderProductCard = (product) => (
    <div className="product-card" key={product.id}>
      <div className="product-image">🌾</div>

      <div className="product-info">
        <span className="category-tag">{product.category}</span>

        <h3>{product.productName}</h3>

        <p>{product.description || "Fresh agricultural produce"}</p>

        <p>👨‍🌾 {product.farmerName || "Farmer"}</p>

        <p>📍 {product.location}</p>

        <p>
          <strong>{formatPrice(product.pricePerUnit)}</strong> / {product.unit}
        </p>

        <p>
          Available: {product.quantity} {product.unit}
        </p>

        <span className="status-tag">{product.status}</span>

        {isBuyer && product.status === "AVAILABLE" && (
          <button
            className="primary-button"
            disabled={submitting || product.quantity <= 0}
            onClick={() => handlePlaceOrder(product)}
          >
            Place Order
          </button>
        )}

        {isFarmer && (
          <div className="button-row">
            <button
              className="secondary-button"
              onClick={() => handleEditProduct(product)}
            >
              Edit
            </button>

            <button
              className="danger-button"
              onClick={() => handleDeleteProduct(product)}
            >
              Delete
            </button>
          </div>
        )}
      </div>
    </div>
  );

  const renderOrderCard = (order) => (
    <div className="order-card" key={order.id}>
      <div className="order-header">
        <h3>Order #{order.id}</h3>
        <span className={`status-tag ${order.status?.toLowerCase()}`}>
          {order.status}
        </span>
      </div>

      <p>
        <strong>Product:</strong> {order.productName}
      </p>

      <p>
        <strong>Quantity:</strong> {order.quantity} {order.unit}
      </p>

      <p>
        <strong>Price:</strong> {formatPrice(order.pricePerUnit)} / {order.unit}
      </p>

      <p>
        <strong>Total:</strong> {formatPrice(order.totalAmount)}
      </p>

      <p>
        <strong>Delivery Address:</strong> {order.deliveryAddress}
      </p>

      {isBuyer && (
        <p>
          <strong>Farmer:</strong> {order.farmerName}
        </p>
      )}

      {isFarmer && (
        <p>
          <strong>Buyer:</strong> {order.buyerName}
        </p>
      )}

      <p>
        <strong>Ordered:</strong>{" "}
        {order.createdAt
          ? new Date(order.createdAt).toLocaleString("en-IN")
          : "Recently"}
      </p>

      <div className="button-row">
        {getStatusActions(order).map((action) => (
          <button
            key={action.status}
            className={action.danger ? "danger-button" : "primary-button"}
            disabled={submitting}
            onClick={() => {
              const confirmed = window.confirm(
                `Are you sure you want to ${action.label.toLowerCase()}?`
              );

              if (confirmed) {
                handleStatusUpdate(order.id, action.status);
              }
            }}
          >
            {action.label}
          </button>
        ))}
      </div>
    </div>
  );

  return (
    <div className="app-layout">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-icon">🌱</span>
          <h2>AgroConnect</h2>
        </div>

        <p className="sidebar-user">
          {user.fullName}
          <br />
          <span>{user.role}</span>
        </p>

        <nav>
          {navigation.map((item) => (
            <button
              key={item}
              className={page === item ? "nav-button active" : "nav-button"}
              onClick={() => {
                setPage(item);
                setError("");

                if (item === "My Products") {
                  loadProducts();
                }

                if (item === "Marketplace") {
                  loadProducts();
                }

                if (item === "My Orders" || item === "Received Orders") {
                  loadOrders();
                }
              }}
            >
              {item === "Dashboard" && "🏠 "}
              {item === "Marketplace" && "🛒 "}
              {item === "Sell Harvest" && "🌾 "}
              {item === "My Products" && "📦 "}
              {item === "My Orders" && "📋 "}
              {item === "Received Orders" && "📬 "}
              {item === "Admin" && "⚙️ "}
              {item}
            </button>
          ))}
        </nav>

        <button className="logout-button" onClick={onLogout}>
          🚪 Logout
        </button>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div>
            <h1>{page}</h1>
            <p>Welcome back, {user.fullName}</p>
          </div>

          <button
            className="secondary-button"
            onClick={refreshData}
            disabled={loading}
          >
            {loading ? "Refreshing..." : "↻ Refresh"}
          </button>
        </header>

        {notification && (
          <div className="notification">
            {notification}
            <button onClick={() => setNotification("")}>×</button>
          </div>
        )}

        {error && <div className="error-message">{error}</div>}

        {page === "Dashboard" && (
          <>
            <div className="welcome-card">
              <h2>Welcome to AgroConnect 🌱</h2>
              <p>
                A digital marketplace connecting agricultural producers and
                buyers directly.
              </p>
            </div>

            <div className="stats-grid">
              <div className="stat-card">
                <span>🌾</span>
                <h3>{products.length}</h3>
                <p>{isFarmer ? "My Products" : "Available Products"}</p>
              </div>

              <div className="stat-card">
                <span>📋</span>
                <h3>{orders.length}</h3>
                <p>{isFarmer ? "Received Orders" : "My Orders"}</p>
              </div>

              <div className="stat-card">
                <span>👤</span>
                <h3>{user.role}</h3>
                <p>Account Type</p>
              </div>
            </div>

            <div className="section-card">
              <h2>Recent Harvest Listings</h2>

              {products.length === 0 ? (
                <p>No products available yet.</p>
              ) : (
                <div className="product-grid">
                  {products.slice(0, 4).map(renderProductCard)}
                </div>
              )}

              <button
                className="primary-button"
                onClick={() => setPage("Marketplace")}
              >
                Browse Marketplace
              </button>
            </div>
          </>
        )}

        {page === "Marketplace" && (
          <section className="section-card">
            <h2>Fresh Harvest Marketplace</h2>

            <div className="filter-row">
              <input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search products, farmer, or location..."
              />

              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
              >
                <option value="All">All Categories</option>
                {categories.map((item) => (
                  <option key={item} value={item}>
                    {item}
                  </option>
                ))}
              </select>
            </div>

            {filteredProducts.length === 0 ? (
              <p>No products match your search.</p>
            ) : (
              <div className="product-grid">
                {filteredProducts.map(renderProductCard)}
              </div>
            )}
          </section>
        )}

        {page === "Sell Harvest" && isFarmer && (
          <section className="section-card">
            <h2>List Your Harvest</h2>

            <form className="listing-form" onSubmit={handleCreateProduct}>
              <label>Product Name</label>
              <input
                name="productName"
                value={listing.productName}
                onChange={handleListingChange}
                placeholder="e.g. Fresh Tomatoes"
                maxLength={100}
                required
              />

              <label>Description</label>
              <textarea
                name="description"
                value={listing.description}
                onChange={handleListingChange}
                placeholder="Describe your harvest..."
                maxLength={500}
              />

              <label>Category</label>
              <select
                name="category"
                value={listing.category}
                onChange={handleListingChange}
                required
              >
                {categories.map((item) => (
                  <option key={item} value={item}>
                    {item}
                  </option>
                ))}
              </select>

              <label>Quantity</label>
              <input
                name="quantity"
                type="number"
                value={listing.quantity}
                onChange={handleListingChange}
                min="0.01"
                step="any"
                required
              />

              <label>Unit</label>
              <select
                name="unit"
                value={listing.unit}
                onChange={handleListingChange}
              >
                <option value="kg">Kilogram (kg)</option>
                <option value="quintal">Quintal</option>
                <option value="ton">Ton</option>
                <option value="piece">Piece</option>
                <option value="bag">Bag</option>
              </select>

              <label>Price Per Unit (₹)</label>
              <input
                name="pricePerUnit"
                type="number"
                value={listing.pricePerUnit}
                onChange={handleListingChange}
                min="0.01"
                step="any"
                required
              />

              <label>Location</label>
              <input
                name="location"
                value={listing.location}
                onChange={handleListingChange}
                placeholder="Village, District"
                maxLength={150}
                required
              />

              <button
                className="primary-button"
                disabled={submitting}
              >
                {submitting ? "Listing..." : "Publish Harvest"}
              </button>
            </form>
          </section>
        )}

        {page === "My Products" && isFarmer && (
          <section className="section-card">
            <h2>My Harvest Listings</h2>

            {products.length === 0 ? (
              <p>You haven't listed any products yet.</p>
            ) : (
              <div className="product-grid">
                {products.map(renderProductCard)}
              </div>
            )}
          </section>
        )}

        {page === "My Orders" && isBuyer && (
          <section className="section-card">
            <h2>My Orders</h2>

            {orders.length === 0 ? (
              <p>You haven't placed any orders yet.</p>
            ) : (
              <div className="order-grid">
                {orders.map(renderOrderCard)}
              </div>
            )}
          </section>
        )}

        {page === "Received Orders" && isFarmer && (
          <section className="section-card">
            <h2>Orders Received From Buyers</h2>

            {orders.length === 0 ? (
              <p>You haven't received any orders yet.</p>
            ) : (
              <div className="order-grid">
                {orders.map(renderOrderCard)}
              </div>
            )}
          </section>
        )}

        {page === "Admin" && isAdmin && (
          <section className="section-card">
            <h2>Administrator Workspace</h2>
            <p>
              Use the backend administration APIs for user management.
              This frontend page is a placeholder for the admin dashboard.
            </p>
          </section>
        )}
      </main>
    </div>
  );
}

export default App;
