
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  ArrowRight,
  Bot,
  Bug,
  ClipboardList,
  FlaskConical,
  LayoutDashboard,
  Leaf,
  LogOut,
  MapPin,
  Package,
  PlusCircle,
  RefreshCw,
  ShieldCheck,
  Sprout,
  Store,
  UserRound,
} from "lucide-react";
import {
  analyzeCropHealth,
  askAgroAI,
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
  getAdminDashboardStats,
  getAllUsers,
  updateUserStatus,
  deleteAdminUser,
  getAdminProducts,
  deleteAdminProduct,
  getAdminOrders,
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
  "All",
  "Vegetables",
  "Fruits",
  "Grains",
  "Pulses",
  "Seeds",
  "Other",
];

const maxProductImages = 5;
const maxProductImageSize = 5 * 1024 * 1024;
const maxAdditionalDetails = 10;
const productImageTypes = ["image/jpeg", "image/png"];

const navigationIcons = {
  Dashboard: LayoutDashboard,
  Marketplace: Store,
  Profile: UserRound,
  "Smart Crop Advisor": Sprout,
  "Fertilizer Guide": FlaskConical,
  "Crop Disease Assistant": Bug,
  "Nearby Crop Finder": MapPin,
  "Agro AI Assistant": Bot,
  "Sell Harvest": PlusCircle,
  "My Products": Package,
  "Received Orders": ClipboardList,
  "My Orders": ClipboardList,
  Admin: ShieldCheck,
};

const crops = [
  {
    name: "Rice",
    soil: ["Clay", "Loamy"],
    ph: [5.5, 7],
    season: ["Kharif", "Rabi"],
    water: "High",
    fertilizer: "NPK 120:60:40",
  },
  {
    name: "Cotton",
    soil: ["Black", "Loamy"],
    ph: [5.8, 8],
    season: ["Kharif"],
    water: "Medium",
    fertilizer: "NPK 120:60:60",
  },
  {
    name: "Maize",
    soil: ["Loamy", "Sandy"],
    ph: [5.5, 7.5],
    season: ["Kharif", "Rabi"],
    water: "Medium",
    fertilizer: "NPK 120:60:40",
  },
  {
    name: "Groundnut",
    soil: ["Sandy", "Loamy"],
    ph: [6, 7.5],
    season: ["Kharif", "Rabi"],
    water: "Low",
    fertilizer: "NPK 20:40:40",
  },
  {
    name: "Red Gram",
    soil: ["Black", "Loamy"],
    ph: [6, 7.5],
    season: ["Kharif"],
    water: "Low",
    fertilizer: "NPK 20:50:20",
  },
  {
    name: "Chilli",
    soil: ["Loamy", "Black"],
    ph: [5.5, 7],
    season: ["Kharif", "Rabi"],
    water: "Medium",
    fertilizer: "NPK 100:50:50",
  },
];

function formatPrice(value) {
  return Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  });
}

function getErrorMessage(error) {
  return (
    error?.response?.data?.message ||
    error?.response?.data?.error ||
    error?.message ||
    "Something went wrong. Please try again."
  );
}

function getList(response) {
  const data = response?.data ?? response;

  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  if (Array.isArray(data?.users)) return data.users;
  if (Array.isArray(data?.products)) return data.products;
  if (Array.isArray(data?.orders)) return data.orders;

  return [];
}

function getProductName(product) {
  return product?.productName || product?.name || "Farm Product";
}

function getProductId(product) {
  return product?.id ?? product?.productId;
}

function getProductImageUrl(imagePath) {
  if (!imagePath) return null;

  return new URL(
    imagePath,
    import.meta.env.VITE_API_BASE_URL || "http://localhost:8080"
  ).toString();
}

function getOrderId(order) {
  return order?.id ?? order?.orderId;
}

function getStatus(order) {
  return String(order?.status || "PENDING").toUpperCase();
}

function getQuantity(product) {
  return Number(product?.quantity || 0);
}

function getRoleName(role) {
  return String(role || "").toUpperCase().replace("ROLE_", "");
}

export default function App() {
  const [user, setUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem("agroconnect_user") || "null");
    } catch {
      return null;
    }
  });

  const saveSession = (data) => {
  const sessionUser = {
    id: data.id,
    fullName: data.fullName,
    email: data.email,
    phone: data.phone || "",
    role: data.role,
  };

  localStorage.setItem("agroconnect_user", JSON.stringify(sessionUser));
  localStorage.setItem("agroconnect_token", data.token);

  setUser(sessionUser);
};

  const logout = () => {
    localStorage.removeItem("agroconnect_token");
    localStorage.removeItem("agroconnect_user");
    setUser(null);
  };

  if (!user) {
    return <AuthScreen onLogin={saveSession} />;
  }

  return <Dashboard user={user} onLogout={logout} />;
}

function AuthScreen({ onLogin }) {
  const [mode, setMode] = useState("login");
  const [form, setForm] = useState({
    fullName: "",
    email: "",
    phone: "",
    password: "",
    role: "BUYER",
  });
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const change = (event) => {
    setForm({ ...form, [event.target.name]: event.target.value });
  };

  const submit = async (event) => {
    event.preventDefault();
    setLoading(true);
    setError("");

    try {
      let response;

      if (mode === "register") {
        response = await registerUser({
          fullName: form.fullName,
          email: form.email,
          phone: form.phone,
          password: form.password,
          role: form.role,
        });
      } else {
        response = await loginUser({
          email: form.email,
          password: form.password,
        });
      }

      onLogin(response.data ?? response);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>🌱 AgroConnect</h1>
        <p>Connecting farmers with better opportunities.</p>

        <div className="auth-tabs">
          <button
            type="button"
            className={mode === "login" ? "active" : ""}
            onClick={() => setMode("login")}
          >
            Login
          </button>

          <button
            type="button"
            className={mode === "register" ? "active" : ""}
            onClick={() => setMode("register")}
          >
            Register
          </button>
        </div>

        <form onSubmit={submit}>
          {mode === "register" && (
            <>
              <label>Full Name</label>
              <input
                name="fullName"
                value={form.fullName}
                onChange={change}
                required
                placeholder="Enter your full name"
              />

              <label>Phone</label>
              <input
                name="phone"
                value={form.phone}
                onChange={change}
                placeholder="Phone number"
              />

              <label>Account Type</label>
              <select name="role" value={form.role} onChange={change}>
                <option value="BUYER">Buyer</option>
                <option value="FARMER">Farmer</option>
              </select>
            </>
          )}

          <label>Email</label>
          <input
            name="email"
            type="email"
            value={form.email}
            onChange={change}
            required
            placeholder="Email address"
          />

          <label>Password</label>
          <input
            name="password"
            type="password"
            value={form.password}
            onChange={change}
            required
            placeholder="Password"
          />

          {error && <div className="error-message">{error}</div>}

          <button type="submit" disabled={loading}>
            {loading
              ? "Please wait..."
              : mode === "login"
                ? "Login"
                : "Create Account"}
          </button>
        </form>

      </div>
    </div>
  );
}

function Dashboard({ user, onLogout }) {
  const [page, setPage] = useState("Dashboard");
  const [products, setProducts] = useState([]);
  const [orders, setOrders] = useState([]);
  const [listing, setListing] = useState(emptyListing);
  const [customListingDetails, setCustomListingDetails] = useState([]);
  const [productPhotos, setProductPhotos] = useState([]);
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState("All");
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [notification, setNotification] = useState("");
  const [error, setError] = useState("");

  const role = getRoleName(user.role);
  const isFarmer = role === "FARMER";
  const isBuyer = role === "BUYER";
  const isAdmin = role === "ADMIN";

  const navItems = [
    "Dashboard",
    "Marketplace",
    "Profile",
    ...(isFarmer
      ? [
          "Smart Crop Advisor",
          "Fertilizer Guide",
          "Crop Disease Assistant",
          "Nearby Crop Finder",
          "Agro AI Assistant",
          "Sell Harvest",
          "My Products",
          "Received Orders",
        ]
      : []),

    ...(isBuyer ? ["My Orders"] : []),

    ...(isAdmin ? ["Admin"] : []),

  ];

  const fetchProducts = useCallback(async () => {
    const response = isFarmer ? await getMyProducts() : await getProducts();
    return getList(response);
  }, [isFarmer]);

  const fetchOrders = useCallback(async () => {
    if (isFarmer) {
      const response = await getReceivedOrders();
      return getList(response);
    } else if (isBuyer) {
      const response = await getMyOrders();
      return getList(response);
    }
    return [];
  }, [isBuyer, isFarmer]);

  const fetchDashboardData = useCallback(
    () => Promise.all([fetchProducts(), fetchOrders()]),
    [fetchOrders, fetchProducts]
  );

  const refreshData = useCallback(async ({ showLoading = true } = {}) => {
    if (showLoading) {
      setLoading(true);
      setError("");
    }

    try {
      const [loadedProducts, loadedOrders] = await fetchDashboardData();
      setProducts(loadedProducts);
      setOrders(loadedOrders);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [fetchDashboardData]);

  useEffect(() => {
    let active = true;
    fetchDashboardData()
      .then(([loadedProducts, loadedOrders]) => {
        if (active) {
          setProducts(loadedProducts);
          setOrders(loadedOrders);
        }
      })
      .catch((err) => {
        if (active) setError(getErrorMessage(err));
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [fetchDashboardData]);

  const notify = (message) => {
    setNotification(message);
    setTimeout(() => setNotification(""), 3500);
  };

  const filteredProducts = products.filter((product) => {
    const name = getProductName(product).toLowerCase();
    const description = String(product.description || "").toLowerCase();
    const location = String(product.location || "").toLowerCase();

    const matchesSearch =
      name.includes(search.toLowerCase()) ||
      description.includes(search.toLowerCase()) ||
      location.includes(search.toLowerCase());

    const matchesCategory =
      category === "All" || product.category === category;

    return matchesSearch && matchesCategory;
  });

  const handleCreateProduct = async (event) => {
    event.preventDefault();

    if (!isFarmer) {
      notify("Only farmers can list harvest products.");
      return;
    }

    if (
      customListingDetails.some(
        ({ name, value }) => !name.trim() || !value.trim()
      )
    ) {
      setError("Enter a name and value for each additional detail.");
      return;
    }

    const additionalDetails = Object.fromEntries(
      customListingDetails.map(({ name, value }) => [name.trim(), value.trim()])
    );
    const normalizedNames = Object.keys(additionalDetails).map((name) =>
      name.toLowerCase()
    );
    if (new Set(normalizedNames).size !== normalizedNames.length) {
      setError("Each additional detail must have a unique name.");
      return;
    }

    setSubmitting(true);
    setError("");

    try {
      await createProduct(
        {
          productName: listing.productName,
          description: listing.description,
          category: listing.category,
          quantity: Number(listing.quantity),
          unit: listing.unit,
          pricePerUnit: Number(listing.pricePerUnit),
          location: listing.location,
          additionalDetails,
        },
        productPhotos
      );

      setListing(emptyListing);
      setCustomListingDetails([]);
      setProductPhotos([]);
      notify("Harvest listed successfully!");
      await refreshData();
      setPage("My Products");
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handlePlaceOrder = async (product) => {
    if (!isBuyer) {
      notify("Only buyers can place orders.");
      return;
    }

    const quantity = Number(
      window.prompt(
        `Available: ${getQuantity(product)} ${product.unit || "kg"}\nEnter order quantity:`,
        "1"
      )
    );

    if (!quantity || quantity <= 0) {
      notify("Please enter a valid quantity.");
      return;
    }

    if (quantity > getQuantity(product)) {
      notify("Requested quantity exceeds available stock.");
      return;
    }

    const deliveryAddress = window.prompt("Enter delivery address:");

    if (!deliveryAddress?.trim()) {
      notify("Delivery address is required.");
      return;
    }

    try {
      await createOrder({
        productId: getProductId(product),
        quantity,
        deliveryAddress: deliveryAddress.trim(),
      });

      notify("Order placed successfully!");
      await refreshData();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleUpdateOrder = async (order, status) => {
    try {
      await updateOrderStatus(getOrderId(order), status);
      notify(`Order updated to ${status}.`);
      await refreshData();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleEditProduct = async (product) => {
    if (!isFarmer) return;

    const price = window.prompt(
      "Enter new price per unit:",
      String(product.pricePerUnit ?? "")
    );

    if (price === null) return;

    const quantity = window.prompt(
      "Enter available quantity:",
      String(product.quantity ?? "")
    );

    if (quantity === null) return;

    if (Number(price) < 0 || Number(quantity) < 0) {
      notify("Price and quantity cannot be negative.");
      return;
    }

    try {
      await updateProduct(getProductId(product), {
        ...product,
        pricePerUnit: Number(price),
        quantity: Number(quantity),
      });

      notify("Product updated.");
      await refreshData();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleDeleteProduct = async (product) => {
    if (!isFarmer) return;

    if (!window.confirm(`Delete ${getProductName(product)}?`)) return;

    try {
      await deleteProduct(getProductId(product));
      notify("Product deleted.");
      await refreshData();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  return (
    <div className="agro-app">
      <aside className="sidebar">
        <div className="brand-lockup">
          <span className="brand-mark"><Sprout aria-hidden="true" /></span>
          <span className="brand-name">
            AgroConnect
            <small>Growing together</small>
          </span>
        </div>

        <div className="sidebar-account">
          <div className="sidebar-avatar" aria-hidden="true">
            {(user.fullName || "A").charAt(0).toUpperCase()}
          </div>
          <div className="sidebar-account-info">
            <p className="sidebar-user">{user.fullName}</p>
            <span className="role-badge">{role}</span>
          </div>
        </div>

        <nav>
          <span className="nav-section-label">WORKSPACE</span>
          {navItems.map((item) => {
            const Icon = navigationIcons[item] || Leaf;
            return (
              <button
                key={item}
                className={page === item ? "active" : ""}
                onClick={() => setPage(item)}
                aria-current={page === item ? "page" : undefined}
              >
                <Icon aria-hidden="true" />
                <span>{item}</span>
              </button>
            );
          })}
        </nav>

        <button className="logout-button" onClick={onLogout}>
          <LogOut aria-hidden="true" />
          Logout
        </button>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div>
            <p className="topbar-eyebrow">AGROCONNECT / {page.toUpperCase()}</p>
            <h1>{page}</h1>
            <p>Welcome back, <strong>{user.fullName}</strong></p>
          </div>

          <div className="topbar-actions">
            <button
              className="topbar-profile"
              onClick={() => setPage("Profile")}
              aria-label={`Open profile for ${user.fullName}`}
            >
              <span className="topbar-profile-avatar" aria-hidden="true">
                {(user.fullName || "A").charAt(0).toUpperCase()}
              </span>
              <span className="topbar-profile-copy">
                <strong>{user.fullName}</strong>
                <small>Profile</small>
              </span>
              <UserRound className="topbar-profile-icon" aria-hidden="true" />
            </button>
            <button className="refresh-button" onClick={refreshData} disabled={loading}>
              <RefreshCw aria-hidden="true" />
              <span>{loading ? "Refreshing..." : "Refresh"}</span>
            </button>
          </div>
        </header>

        {notification && (
          <div className="success-message">{notification}</div>
        )}

        {error && (
          <div className="error-message">
            {error}
            <button onClick={() => setError("")}>×</button>
          </div>
        )}

        {loading && <p>Loading AgroConnect data...</p>}

        {page === "Dashboard" && (
          <DashboardHome
            products={products}
            orders={orders}
            isFarmer={isFarmer}
            isBuyer={isBuyer}
            onNavigate={setPage}
          />
        )}
        {page === "Profile" && (
          <UserProfile user={user} onLogout={onLogout} />
        )}
        {page === "Marketplace" && (
          <Marketplace
            products={filteredProducts}
            search={search}
            setSearch={setSearch}
            category={category}
            setCategory={setCategory}
            onOrder={handlePlaceOrder}
            isBuyer={isBuyer}
          />
        )}

        {page === "Sell Harvest" && isFarmer && (
          <SellHarvest
            listing={listing}
            setListing={setListing}
            customDetails={customListingDetails}
            setCustomDetails={setCustomListingDetails}
            photos={productPhotos}
            setPhotos={setProductPhotos}
            onSubmit={handleCreateProduct}
            submitting={submitting}
          />
        )}

        {page === "My Products" && isFarmer && (
          <MyProducts
            products={products}
            onEdit={handleEditProduct}
            onDelete={handleDeleteProduct}
          />
        )}

        {page === "My Orders" && isBuyer && (
          <Orders orders={orders} isFarmer={false} onUpdate={handleUpdateOrder} />
        )}

        {page === "Received Orders" && isFarmer && (
          <Orders orders={orders} isFarmer onUpdate={handleUpdateOrder} />
        )}

        {isFarmer && page === "Smart Crop Advisor" && (
          <SmartCropAdvisor />
        )}

        {isFarmer && page === "Fertilizer Guide" && <FertilizerGuide />}

        {isFarmer && page === "Crop Disease Assistant" && (
          <CropDiseaseAssistant />
        )}

        {isFarmer && page === "Nearby Crop Finder" && (
          <NearbyCropFinder
            products={products}
            setSearch={setSearch}
            setCategory={setCategory}
            onNavigate={setPage}
          />
        )}

        {isFarmer && page === "Agro AI Assistant" && <AgroAIAssistant />}

        {page === "Admin" && isAdmin && <AdminPanel />}
      </main>
    </div>
  );
}

function UserProfile({ user, onLogout }) {
  const role = getRoleName(user?.role);
  const fullName = user?.fullName || "AgroConnect User";
  const initials = fullName
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((name) => name[0])
    .join("")
    .toUpperCase();

  return (
    <section className="profile-page">
      <div className="profile-header">
        <div className="profile-avatar" aria-hidden="true">
          {initials || "A"}
        </div>
        <div className="profile-header-info">
          <h2>{fullName}</h2>
          <span className="role-badge">{role || "User"}</span>
          <p>AgroConnect account details</p>
        </div>
      </div>

      <h2 className="profile-section-title">Personal Details</h2>
      <div className="profile-details">
        <div className="profile-detail-card">
          <span className="profile-detail-icon"><UserRound aria-hidden="true" /></span>
          <div>
            <label>Full Name</label>
            <h3>{fullName}</h3>
          </div>
        </div>

        <div className="profile-detail-card">
          <span className="profile-detail-icon"><span aria-hidden="true">✉</span></span>
          <div>
            <label>Email Address</label>
            <h3>{user?.email || "Not available"}</h3>
          </div>
        </div>

        <div className="profile-detail-card">
          <span className="profile-detail-icon"><span aria-hidden="true">☎</span></span>
          <div>
            <label>Phone Number</label>
            <h3>{user?.phone || "Not provided"}</h3>
          </div>
        </div>

        <div className="profile-detail-card">
          <span className="profile-detail-icon"><ShieldCheck aria-hidden="true" /></span>
          <div>
            <label>Account Role</label>
            <h3>{role || "User"}</h3>
          </div>
        </div>
      </div>

      <div className="profile-actions">
        <button type="button" className="logout-button" onClick={onLogout}>
          Logout
        </button>
      </div>
    </section>
  );
}

function DashboardHome({ products, orders, isFarmer, isBuyer, onNavigate }) {
  const totalProducts = products.length;

  const pendingOrders = orders.filter(
    (order) => getStatus(order) === "PENDING"
  ).length;

  const totalStock = products.reduce(
    (total, product) => total + getQuantity(product),
    0
  );

  return (
    <div>
      <section className="dashboard-hero">
        <div className="dashboard-hero-content">
          <span className="hero-eyebrow">
            <Leaf aria-hidden="true" />
            {isFarmer ? "FARMER WORKSPACE" : isBuyer ? "BUYER WORKSPACE" : "ADMIN WORKSPACE"}
          </span>
          <h2>
            {isFarmer
              ? "Your harvest, reaching further."
              : isBuyer
                ? "Good food starts with great growers."
                : "A clearer view of your marketplace."}
          </h2>
          <p>
            {isFarmer
              ? "Manage your listings, follow orders, and find practical tools for your farm."
              : isBuyer
                ? "Discover fresh local harvests and keep every order in one place."
                : "Keep an eye on users, listings, and the health of your marketplace."}
          </p>
          <button
            type="button"
            className="hero-action"
            onClick={() => onNavigate(isFarmer ? "Sell Harvest" : "Marketplace")}
          >
            {isFarmer ? "List a harvest" : "Explore marketplace"}
            <ArrowRight aria-hidden="true" />
          </button>
        </div>
        <div className="hero-illustration" aria-hidden="true">
          <div className="hero-sun" />
          <div className="hero-field hero-field-back" />
          <div className="hero-field hero-field-front" />
          <Sprout className="hero-sprout" />
        </div>
      </section>

      <div className="stats-grid">
        <StatCard title="Available Listings" value={totalProducts} icon="🌾" />
        <StatCard title="Total Stock" value={totalStock} icon="📦" />
        <StatCard title="Orders" value={orders.length} icon="🛒" />
        <StatCard title="Pending Orders" value={pendingOrders} icon="⏳" />
      </div>

      {isFarmer && (
        <section className="panel">
          <h2>🌱 Agricultural Tools & Suggestions</h2>
          <p>Explore smart farming resources and marketplace features.</p>

          <div className="tool-grid">
            <ToolCard
              icon="🌱"
              title="Smart Crop Advisor"
              description="Get crop suggestions using soil type, pH, season, and water availability."
              onClick={() => onNavigate("Smart Crop Advisor")}
            />

            <ToolCard
              icon="🧪"
              title="Fertilizer Guide"
              description="Understand NPK nutrients and fertilizer basics."
              onClick={() => onNavigate("Fertilizer Guide")}
            />

            <ToolCard
              icon="🦠"
              title="Crop Disease Assistant"
              description="Get guidance on identifying common crop problems."
              onClick={() => onNavigate("Crop Disease Assistant")}
            />

            <ToolCard
              icon="📍"
              title="Nearby Crop Finder"
              description="Explore products by location."
              onClick={() => onNavigate("Nearby Crop Finder")}
            />

            <ToolCard
              icon="🤖"
              title="Agro AI Assistant"
              description="Open the agricultural assistant interface."
              onClick={() => onNavigate("Agro AI Assistant")}
            />
          </div>
        </section>
      )}

      <section className="panel">
        <h2>Quick Actions</h2>

        <div className="quick-actions">
          {isFarmer && (
            <button onClick={() => onNavigate("Sell Harvest")}>
              + Sell Harvest
            </button>
          )}

          <button onClick={() => onNavigate("Marketplace")}>
            Browse Marketplace
          </button>

          {isFarmer && (
            <button onClick={() => onNavigate("Received Orders")}>
              View Received Orders
            </button>
          )}

          {isBuyer && (
            <button onClick={() => onNavigate("My Orders")}>
              Track My Orders
            </button>
          )}
        </div>
      </section>

      <section className="panel">
        <h2>Recent Harvest Listings</h2>

        {products.length === 0 ? (
          <p>No listings available yet.</p>
        ) : (
          <div className="product-grid">
            {products.slice(0, 4).map((product) => (
              <ProductCard key={getProductId(product)} product={product} />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}

function StatCard({ title, value, icon }) {
  return (
    <div className="stat-card">
      <span>{icon}</span>
      <div>
        <p>{title}</p>
        <h2>{value}</h2>
      </div>
    </div>
  );
}

function ToolCard({ icon, title, description, onClick }) {
  return (
    <button className="tool-card" onClick={onClick}>
      <span className="tool-icon">{icon}</span>
      <h3>{title}</h3>
      <p>{description}</p>
      <span className="tool-link">Open Tool →</span>
    </button>
  );
}

function Marketplace({
  products,
  search,
  setSearch,
  category,
  setCategory,
  onOrder,
  isBuyer,
}) {
  return (
    <section className="panel">
      <h2>Fresh Harvest Marketplace</h2>
      <p>Browse available agricultural products.</p>

      <div className="filter-row">
        <input
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder="Search product or location..."
        />

        <select
          value={category}
          onChange={(event) => setCategory(event.target.value)}
        >
          {categories.map((item) => (
            <option key={item} value={item}>
              {item}
            </option>
          ))}
        </select>
      </div>

      {products.length === 0 ? (
        <p>No matching products found.</p>
      ) : (
        <div className="product-grid">
          {products.map((product) => (
            <ProductCard
              key={getProductId(product)}
              product={product}
              onOrder={onOrder}
              isBuyer={isBuyer}
            />
          ))}
        </div>
      )}
    </section>
  );
}

function ProductCard({ product, onOrder, isBuyer, farmerActions }) {
  const [selectedImageIndex, setSelectedImageIndex] = useState(0);
  const imageUrls = Array.isArray(product.imageUrls) ? product.imageUrls : [];
  const additionalDetails = Object.entries(product.additionalDetails || {});
  const imageUrl = getProductImageUrl(imageUrls[selectedImageIndex]);

  return (
    <div className="product-card">
      <div className={`product-icon${imageUrl ? " has-image" : ""}`}>
        {imageUrl ? (
          <img
            src={imageUrl}
            alt={`${getProductName(product)} harvest`}
            loading="lazy"
          />
        ) : (
          <span aria-hidden="true">🌾</span>
        )}
      </div>
      {imageUrls.length > 1 && (
        <div
          className="product-image-thumbnails"
          role="group"
          aria-label={`${getProductName(product)} photos`}
        >
          {imageUrls.map((imagePath, index) => (
            <button
              type="button"
              key={imagePath}
              className={index === selectedImageIndex ? "active" : ""}
              onClick={() => setSelectedImageIndex(index)}
              aria-label={`Show photo ${index + 1} of ${getProductName(product)}`}
              aria-pressed={index === selectedImageIndex}
            >
              <img
                src={getProductImageUrl(imagePath)}
                alt=""
                loading="lazy"
              />
            </button>
          ))}
        </div>
      )}
      <h3>{getProductName(product)}</h3>
      <span className="category-badge">{product.category}</span>

      <p>{product.description || "Fresh agricultural harvest."}</p>

      <div className="product-info">
        <span>Quantity</span>
        <strong>
          {product.quantity} {product.unit || "kg"}
        </strong>
      </div>

      <div className="product-info">
        <span>Price per unit</span>
        <strong>{formatPrice(product.pricePerUnit)}</strong>
      </div>

      <div className="product-info">
        <span>Location</span>
        <strong>{product.location || "Not specified"}</strong>
      </div>

      {additionalDetails.length > 0 && (
        <dl className="product-additional-details">
          {additionalDetails.map(([name, value]) => (
            <div className="product-info" key={name}>
              <dt>{name}</dt>
              <dd>{value}</dd>
            </div>
          ))}
        </dl>
      )}

      {isBuyer && onOrder && (
        <button onClick={() => onOrder(product)}>Place Order</button>
      )}

      {farmerActions}
    </div>
  );
}

function SellHarvest({
  listing,
  setListing,
  customDetails,
  setCustomDetails,
  photos,
  setPhotos,
  onSubmit,
  submitting,
}) {
  const [photoError, setPhotoError] = useState("");

  const previews = useMemo(
    () =>
      photos.map((file) => ({
        file,
        url: URL.createObjectURL(file),
      })),
    [photos]
  );

  useEffect(
    () => () => previews.forEach((preview) => URL.revokeObjectURL(preview.url)),
    [previews]
  );

  const change = (event) => {
    setListing({ ...listing, [event.target.name]: event.target.value });
  };

  const changeCustomDetail = (index, field, value) => {
    setCustomDetails((current) =>
      current.map((detail, detailIndex) =>
        detailIndex === index ? { ...detail, [field]: value } : detail
      )
    );
  };

  const changePhotos = (event) => {
    const files = Array.from(event.target.files || []);
    event.target.value = "";

    if (files.length > maxProductImages) {
      setPhotos([]);
      setPhotoError(`Choose no more than ${maxProductImages} photos.`);
      return;
    }

    const invalidType = files.find(
      (file) => !productImageTypes.includes(file.type)
    );

    if (invalidType) {
      setPhotos([]);
      setPhotoError("Photos must be JPG or PNG files.");
      return;
    }

    const oversizedFile = files.find(
      (file) => file.size > maxProductImageSize
    );

    if (oversizedFile) {
      setPhotos([]);
      setPhotoError("Each photo must be 5 MB or smaller.");
      return;
    }

    setPhotoError("");
    setPhotos(files);
  };

  return (
    <section className="panel">
      <h2>Sell Your Harvest</h2>
      <p>List your agricultural products for buyers.</p>

      <form className="form-grid" onSubmit={onSubmit}>
        <label>
          Product Name
          <input
            name="productName"
            value={listing.productName}
            onChange={change}
            required
          />
        </label>

        <label>
          Category
          <select name="category" value={listing.category} onChange={change}>
            {categories.slice(1).map((item) => (
              <option key={item}>{item}</option>
            ))}
          </select>
        </label>

        <label>
          Quantity
          <input
            type="number"
            name="quantity"
            min="0.01"
            step="0.01"
            value={listing.quantity}
            onChange={change}
            required
          />
        </label>

        <label>
          Unit
          <select name="unit" value={listing.unit} onChange={change}>
            <option value="kg">Kilogram (kg)</option>
            <option value="quintal">Quintal</option>
            <option value="ton">Ton</option>
            <option value="piece">Piece</option>
            <option value="bag">Bag</option>
          </select>
        </label>

        <label>
          Price Per Unit (₹)
          <input
            type="number"
            name="pricePerUnit"
            min="0"
            step="0.01"
            value={listing.pricePerUnit}
            onChange={change}
            required
          />
        </label>

        <label>
          Location
          <input
            name="location"
            value={listing.location}
            onChange={change}
            required
            placeholder="Village / Town / District"
          />
        </label>

        <label className="full-width">
          Description
          <textarea
            name="description"
            value={listing.description}
            onChange={change}
            rows="4"
          />
        </label>

        <fieldset className="custom-details full-width">
          <legend>Additional details (optional)</legend>
          <p>Add information that helps buyers understand your product.</p>
          {customDetails.map((detail, index) => (
            <div className="custom-detail-row" key={index}>
              <label>
                Detail name
                <input
                  value={detail.name}
                  onChange={(event) =>
                    changeCustomDetail(index, "name", event.target.value)
                  }
                  maxLength="60"
                  placeholder="e.g. Harvest date"
                  required
                />
              </label>
              <label>
                Value
                <input
                  value={detail.value}
                  onChange={(event) =>
                    changeCustomDetail(index, "value", event.target.value)
                  }
                  maxLength="300"
                  placeholder="Enter a value"
                  required
                />
              </label>
              <button
                type="button"
                className="remove-detail-button"
                onClick={() =>
                  setCustomDetails((current) =>
                    current.filter((_, detailIndex) => detailIndex !== index)
                  )
                }
                aria-label={`Remove additional detail ${index + 1}`}
              >
                Remove
              </button>
            </div>
          ))}
          <button
            type="button"
            className="add-detail-button"
            onClick={() =>
              setCustomDetails((current) => [
                ...current,
                { name: "", value: "" },
              ])
            }
            disabled={customDetails.length >= maxAdditionalDetails}
          >
            Add a detail
          </button>
          <span className="upload-help">
            Add up to {maxAdditionalDetails} details, such as harvest date,
            farming method, or quality grade.
          </span>
        </fieldset>

        <label className="full-width upload-field">
          Product Photos
          <input
            type="file"
            accept="image/jpeg,image/png"
            multiple
            onChange={changePhotos}
            aria-describedby="product-photo-help"
          />
          <span id="product-photo-help" className="upload-help">
            Add up to 5 JPG or PNG photos. Each photo can be up to 5 MB.
          </span>
        </label>

        {photoError && (
          <p className="photo-error full-width" role="alert">
            {photoError}
          </p>
        )}

        {previews.length > 0 && (
          <div className="photo-preview-grid full-width">
            {previews.map((preview, index) => (
              <figure className="photo-preview" key={preview.url}>
                <img src={preview.url} alt={`Selected photo ${index + 1}`} />
                <figcaption>{preview.file.name}</figcaption>
                <button
                  type="button"
                  className="remove-photo-button"
                  onClick={() =>
                    setPhotos((current) =>
                      current.filter((_, photoIndex) => photoIndex !== index)
                    )
                  }
                  aria-label={`Remove ${preview.file.name}`}
                >
                  ×
                </button>
              </figure>
            ))}
          </div>
        )}

        <button disabled={submitting}>
          {submitting ? "Publishing..." : "Publish Listing"}
        </button>
      </form>
    </section>
  );
}

function MyProducts({ products, onEdit, onDelete }) {
  return (
    <section className="panel">
      <h2>My Harvest Products</h2>

      {products.length === 0 ? (
        <p>You haven't listed any products yet.</p>
      ) : (
        <div className="product-grid">
          {products.map((product) => (
            <ProductCard
              key={getProductId(product)}
              product={product}
              farmerActions={
                <div className="card-actions">
                  <button onClick={() => onEdit(product)}>Edit</button>
                  <button
                    className="danger-button"
                    onClick={() => onDelete(product)}
                  >
                    Delete
                  </button>
                </div>
              }
            />
          ))}
        </div>
      )}
    </section>
  );
}

function Orders({ orders, isFarmer, onUpdate }) {
  const getActions = (order) => {
    const status = getStatus(order);

    if (isFarmer) {
      if (status === "PENDING") {
        return (
          <>
            <button onClick={() => onUpdate(order, "CONFIRMED")}>
              Confirm
            </button>

            <button
              className="danger-button"
              onClick={() => onUpdate(order, "REJECTED")}
            >
              Reject
            </button>
          </>
        );
      }

      if (status === "CONFIRMED") {
        return (
          <button onClick={() => onUpdate(order, "PROCESSING")}>
            Start Processing
          </button>
        );
      }

      if (status === "PROCESSING") {
        return (
          <button onClick={() => onUpdate(order, "SHIPPED")}>
            Mark Shipped
          </button>
        );
      }

      if (status === "SHIPPED") {
        return (
          <button onClick={() => onUpdate(order, "DELIVERED")}>
            Mark Delivered
          </button>
        );
      }
    } else if (status === "PENDING") {
      return (
        <button
          className="danger-button"
          onClick={() => onUpdate(order, "CANCELLED")}
        >
          Cancel Order
        </button>
      );
    }

    return null;
  };

  return (
    <section className="panel">
      <h2>{isFarmer ? "Orders Received" : "My Orders"}</h2>

      {orders.length === 0 ? (
        <p>No orders available.</p>
      ) : (
        <div className="order-list">
          {orders.map((order) => (
            <div className="order-card" key={getOrderId(order)}>
              <div>
                <h3>
                  {order.productName ||
                    order.product?.productName ||
                    "Harvest Order"}
                </h3>

                <p>Order ID: {getOrderId(order)}</p>
                <p>Quantity: {order.quantity}</p>
                <p>Total: {formatPrice(order.totalPrice)}</p>
                <p>Delivery: {order.deliveryAddress || "Not specified"}</p>
                <p>
                  Buyer: {order.buyerName || order.buyer?.fullName || "Buyer"}
                </p>
                <p>
                  Farmer: {order.farmerName || order.farmer?.fullName || "Farmer"}
                </p>
              </div>

              <div>
                <span className={`status-badge ${getStatus(order).toLowerCase()}`}>
                  {getStatus(order)}
                </span>

                <div className="card-actions">{getActions(order)}</div>
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}

// Combined Soil & Crop Advisor + Smart Crop Suggestions
function SmartCropAdvisor() {
  const [soil, setSoil] = useState("Black");
  const [ph, setPh] = useState("7");
  const [season, setSeason] = useState("Kharif");
  const [water, setWater] = useState("Medium");
  const [results, setResults] = useState(null);

  const advise = (event) => {
    event.preventDefault();

    const value = Number(ph);

    if (ph === "" || value < 0 || value > 14) {
      setResults([]);
      return;
    }

    const matching = crops.filter(
      (crop) =>
        crop.soil.includes(soil) &&
        value >= crop.ph[0] &&
        value <= crop.ph[1] &&
        crop.season.includes(season) &&
        (water === "Any" || crop.water === water)
    );

    setResults(matching);
  };

  return (
    <section className="panel">
      <h2>🌱 Smart Crop Advisor</h2>
      <p>
        Find suitable crops using your soil type, soil pH, season, and water
        availability. This combines the Soil & Crop Advisor and Smart Crop
        Suggestions into one tool.
      </p>

      <form className="form-grid" onSubmit={advise}>
        <label>
          Soil Type
          <select value={soil} onChange={(e) => setSoil(e.target.value)}>
            <option>Black</option>
            <option>Clay</option>
            <option>Loamy</option>
            <option>Sandy</option>
          </select>
        </label>

        <label>
          Soil pH (0–14)
          <input
            type="number"
            min="0"
            max="14"
            step="0.1"
            value={ph}
            onChange={(e) => setPh(e.target.value)}
            required
          />
        </label>

        <label>
          Season
          <select value={season} onChange={(e) => setSeason(e.target.value)}>
            <option>Kharif</option>
            <option>Rabi</option>
          </select>
        </label>

        <label>
          Water Availability
          <select value={water} onChange={(e) => setWater(e.target.value)}>
            <option>Any</option>
            <option>Low</option>
            <option>Medium</option>
            <option>High</option>
          </select>
        </label>

        <button type="submit">Find Suitable Crops</button>
      </form>

      {results !== null && (
        <div className="recommendation-list">
          <h3>🌾 Recommended Crop Matches</h3>

          {results.length === 0 ? (
            <p>
              No crop matches these selections in our sample guide. Try changing
              your soil, pH, season, or water availability.
            </p>
          ) : (
            <div className="product-grid">
              {results.map((crop) => (
                <div className="recommendation-card" key={crop.name}>
                  <h3>🌱 {crop.name}</h3>
                  <p>Suitable soil: {crop.soil.join(", ")}</p>
                  <p>
                    Suitable pH: {crop.ph[0]} – {crop.ph[1]}
                  </p>
                  <p>Season: {crop.season.join(", ")}</p>
                  <p>Water requirement: {crop.water}</p>
                  <p>General fertilizer reference: {crop.fertilizer}</p>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      <p className="disclaimer">
        These are sample rule-based recommendations, not laboratory-based soil
        analysis or live weather and market predictions. Confirm soil nutrient
        levels and local crop suitability with your agricultural extension
        officer before making major crop investment decisions.
      </p>
    </section>
  );
}

function FertilizerGuide() {
  const [crop, setCrop] = useState("Rice");

  const selectedCrop = crops.find((item) => item.name === crop);

  return (
    <section className="panel">
      <h2>🧪 Fertilizer Guide</h2>
      <p>
        NPK refers to Nitrogen (N), Phosphorus (P), and Potassium (K).
        These nutrients support different aspects of crop growth.
      </p>

      <div className="nutrient-grid">
        <div className="nutrient-card">
          <h2>N</h2>
          <h3>Nitrogen</h3>
          <p>Supports leaf growth and vegetative development.</p>
        </div>

        <div className="nutrient-card">
          <h2>P</h2>
          <h3>Phosphorus</h3>
          <p>Supports roots, energy transfer, and early growth.</p>
        </div>

        <div className="nutrient-card">
          <h2>K</h2>
          <h3>Potassium</h3>
          <p>Supports plant strength and water regulation.</p>
        </div>
      </div>

      <label>
        Select Crop
        <select value={crop} onChange={(e) => setCrop(e.target.value)}>
          {crops.map((item) => (
            <option key={item.name}>{item.name}</option>
          ))}
        </select>
      </label>

      {selectedCrop && (
        <div className="recommendation-card">
          <h3>{selectedCrop.name} - Example NPK Reference</h3>
          <p>{selectedCrop.fertilizer}</p>
          <p>
            This is a broad reference only. Actual nutrient application should
            be based on soil testing, crop stage, local recommendations, and
            fertilizer product instructions.
          </p>
        </div>
      )}
    </section>
  );
}

function CropDiseaseAssistant() {
  const [crop, setCrop] = useState("");
  const [symptoms, setSymptoms] = useState("");
  const [image, setImage] = useState(null);
  const [result, setResult] = useState("");
  const [loading, setLoading] = useState(false);
  const analyze = async (event) => {
    event.preventDefault();

    if (!symptoms.trim() && !image) {
      setResult("Describe the symptoms or upload a crop photo.");
      return;
    }

    setLoading(true);
    setResult("");

    try {
      const response = await analyzeCropHealth({ crop, symptoms, image });
      setResult(response.data.answer);
    } catch (error) {
      setResult(getErrorMessage(error));
    } finally {
      setLoading(false);
    }
  };

  return (
    <section className="panel">
      <h2>🦠 Crop Disease Assistant</h2>
      <p>
        Describe symptoms or upload a clear crop photo for preliminary AI
        guidance. Results are not a confirmed diagnosis.
      </p>

      <form className="form-grid" onSubmit={analyze}>
        <label>
          Crop Name
          <input
            value={crop}
            onChange={(e) => setCrop(e.target.value)}
            required
            placeholder="Rice, cotton, chilli..."
          />
        </label>

        <label className="full-width">
          Symptoms
          <textarea
            rows="4"
            value={symptoms}
            onChange={(e) => setSymptoms(e.target.value)}
            placeholder="Yellow leaves, spots, wilting..."
          />
        </label>

        <label className="full-width">
          Upload Crop Image
          <input
            type="file"
            accept="image/jpeg,image/png"
            onChange={(event) => {
              const file = event.target.files?.[0] || null;
              if (file && !["image/jpeg", "image/png"].includes(file.type)) {
                setImage(null);
                setResult("Crop photos must be JPG or PNG files.");
                event.target.value = "";
                return;
              }
              if (file && file.size > 5 * 1024 * 1024) {
                setImage(null);
                setResult("Crop photos must be 5 MB or smaller.");
                event.target.value = "";
                return;
              }
              setImage(file);
              setResult("");
            }}
          />
          <span className="upload-help">
            JPG or PNG, up to 5 MB. Your photo is sent to OpenAI for analysis.
          </span>
        </label>

        <button disabled={loading}>
          {loading ? "Analyzing..." : "Analyze Crop"}
        </button>
      </form>

      {result && <div className="recommendation-card">{result}</div>}
      <p className="disclaimer">
        AI guidance can be incomplete or incorrect. Consult a local
        agricultural expert before treatment, especially before using chemicals.
      </p>
    </section>
  );
}

function NearbyCropFinder({ products, setSearch, setCategory, onNavigate }) {
  const [location, setLocation] = useState("");

  const searchLocation = (event) => {
    event.preventDefault();
    setSearch(location);
    setCategory("All");
    onNavigate("Marketplace");
  };

  const nearby = products.filter((product) =>
    String(product.location || "")
      .toLowerCase()
      .includes(location.toLowerCase())
  );

  return (
    <section className="panel">
      <h2>📍 Nearby Crop Finder</h2>
      <p>Search agricultural listings by village, town, or district.</p>

      <form className="filter-row" onSubmit={searchLocation}>
        <input
          value={location}
          onChange={(e) => setLocation(e.target.value)}
          placeholder="Enter location..."
          required
        />

        <button>Search Marketplace</button>
      </form>

      {location && (
        <>
          <h3>Matching listings in this dataset</h3>

          {nearby.length === 0 ? (
            <p>No matching listings found in currently loaded products.</p>
          ) : (
            <div className="product-grid">
              {nearby.map((product) => (
                <ProductCard key={getProductId(product)} product={product} />
              ))}
            </div>
          )}
        </>
      )}
    </section>
  );
}

function AgroAIAssistant() {
  const [question, setQuestion] = useState("");
  const [messages, setMessages] = useState([
    {
      role: "assistant",
      text: "Welcome to Agro AI Assistant. Ask a question about crops, soil, irrigation, or farming practices.",
    },
  ]);
  const [loading, setLoading] = useState(false);
  const sendMessage = async (event) => {
    event.preventDefault();

    if (!question.trim()) return;

    const userMessage = question.trim();

    setMessages((previous) => [
      ...previous,
      { role: "user", text: userMessage },
    ]);

    setQuestion("");
    setLoading(true);

    try {
      const history = messages
        .slice(1)
        .slice(-10)
        .map(({ role, text }) => ({ role, content: text }));
      const response = await askAgroAI(userMessage, history);

      setMessages((previous) => [
        ...previous,
        {
          role: "assistant",
          text: response.data.answer,
        },
      ]);
    } catch (error) {
      setMessages((previous) => [
        ...previous,
        { role: "assistant", text: getErrorMessage(error) },
      ]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <section className="panel">
      <h2>🤖 Agro AI Assistant</h2>
      <p>
        Agricultural chatbot interface for crop, soil, irrigation, and farming
        questions.
      </p>

      <div className="chat-window">
        {messages.map((message, index) => (
          <div
            key={index}
            className={`chat-message ${message.role === "user" ? "user-message" : "assistant-message"}`}
          >
            <strong>{message.role === "user" ? "You" : "Agro AI"}</strong>
            <p>{message.text}</p>
          </div>
        ))}
      </div>

      <form className="chat-form" onSubmit={sendMessage}>
        <input
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder="Ask an agricultural question..."
          required
        />

        <button disabled={loading}>
          {loading ? "Sending..." : "Send"}
        </button>
      </form>
    </section>
  );
}

// ADMIN PANEL
function AdminPanel() {
  const [stats, setStats] = useState(null);
  const [users, setUsers] = useState([]);
  const [products, setProducts] = useState([]);
  const [orders, setOrders] = useState([]);

  const [activeTab, setActiveTab] = useState("Overview");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const fetchAdminData = useCallback(
    () =>
      Promise.all([
        getAdminDashboardStats(),
        getAllUsers(),
        getAdminProducts(),
        getAdminOrders(),
      ]),
    []
  );

  const applyAdminData = useCallback(
    ([statsResponse, usersResponse, productsResponse, ordersResponse]) => {
      setStats(statsResponse.data);
      setUsers(getList(usersResponse));
      setProducts(getList(productsResponse));
      setOrders(getList(ordersResponse));
    },
    []
  );

  const loadAdminData = useCallback(async ({ showLoading = true } = {}) => {
    if (showLoading) {
      setLoading(true);
      setError("");
    }

    try {
      applyAdminData(await fetchAdminData());
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [applyAdminData, fetchAdminData]);

  useEffect(() => {
    let active = true;
    fetchAdminData()
      .then((data) => {
        if (active) applyAdminData(data);
      })
      .catch((err) => {
        if (active) setError(getErrorMessage(err));
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [applyAdminData, fetchAdminData]);

  const notifyAdmin = (text) => {
    setMessage(text);
    setTimeout(() => setMessage(""), 3000);
  };

  const handleToggleUser = async (user) => {
    const enabled = !user.enabled;

    if (
      !window.confirm(
        `${enabled ? "Enable" : "Disable"} account for ${user.fullName}?`
      )
    ) {
      return;
    }

    try {
      await updateUserStatus(user.id, enabled);
      notifyAdmin(`User account ${enabled ? "enabled" : "disabled"}.`);
      await loadAdminData();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleDeleteUser = async (user) => {
    if (
      !window.confirm(
        `Delete user ${user.fullName}?\n\nThis action may be restricted if the user has related products or orders.`
      )
    ) {
      return;
    }

    try {
      await deleteAdminUser(user.id);
      notifyAdmin("User deleted.");
      await loadAdminData();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleDeleteProduct = async (product) => {
    if (!window.confirm(`Delete ${getProductName(product)}?`)) {
      return;
    }

    try {
      await deleteAdminProduct(getProductId(product));
      notifyAdmin("Product deleted.");
      await loadAdminData();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const statCards = stats
    ? [
        { title: "Total Users", value: stats.totalUsers, icon: "👥" },
        { title: "Farmers", value: stats.totalFarmers, icon: "🌾" },
        { title: "Buyers", value: stats.totalBuyers, icon: "🛒" },
        { title: "Admins", value: stats.totalAdmins, icon: "🛡️" },
        { title: "Enabled Accounts", value: stats.enabledUsers, icon: "✅" },
        { title: "Disabled Accounts", value: stats.disabledUsers, icon: "🚫" },
        { title: "Total Products", value: stats.totalProducts, icon: "📦" },
        { title: "Available Products", value: stats.availableProducts, icon: "🌱" },
        { title: "Out of Stock", value: stats.outOfStockProducts, icon: "📉" },
        { title: "Total Orders", value: stats.totalOrders, icon: "🧾" },
        { title: "Pending Orders", value: stats.pendingOrders, icon: "⏳" },
        { title: "Completed Orders", value: stats.completedOrders, icon: "🎉" },
      ]
    : [];

  return (
    <section className="panel admin-panel">
      <div className="admin-header">
        <div>
          <h2>🛡️ AgroConnect Admin Dashboard</h2>
          <p>Monitor users, agricultural listings, and marketplace orders.</p>
        </div>

        <button onClick={loadAdminData} disabled={loading}>
          {loading ? "Loading..." : "↻ Refresh Admin Data"}
        </button>
      </div>

      {message && <div className="success-message">{message}</div>}

      {error && (
        <div className="error-message">
          {error}
          <button onClick={() => setError("")}>×</button>
        </div>
      )}

      <div className="admin-tabs">
        {["Overview", "Users", "Products", "Orders"].map((tab) => (
          <button
            key={tab}
            className={activeTab === tab ? "active" : ""}
            onClick={() => setActiveTab(tab)}
          >
            {tab}
          </button>
        ))}
      </div>

      {loading && !stats && <p>Loading administrator dashboard...</p>}

      {activeTab === "Overview" && stats && (
        <>
          <div className="stats-grid">
            {statCards.map((item) => (
              <StatCard
                key={item.title}
                title={item.title}
                value={item.value}
                icon={item.icon}
              />
            ))}
          </div>

          <div className="admin-summary-grid">
            <div className="recommendation-card">
              <h3>👥 User Summary</h3>
              <p>Total users: {stats.totalUsers}</p>
              <p>Farmers: {stats.totalFarmers}</p>
              <p>Buyers: {stats.totalBuyers}</p>
              <p>Admins: {stats.totalAdmins}</p>
              <p>Enabled accounts: {stats.enabledUsers}</p>
              <p>Disabled accounts: {stats.disabledUsers}</p>
            </div>

            <div className="recommendation-card">
              <h3>🌾 Marketplace Summary</h3>
              <p>Total products: {stats.totalProducts}</p>
              <p>Available: {stats.availableProducts}</p>
              <p>Out of stock: {stats.outOfStockProducts}</p>
            </div>

            <div className="recommendation-card">
              <h3>🛒 Order Summary</h3>
              <p>Total orders: {stats.totalOrders}</p>
              <p>Pending: {stats.pendingOrders}</p>
              <p>Completed: {stats.completedOrders}</p>
            </div>
          </div>
        </>
      )}

      {activeTab === "Users" && (
        <div className="admin-table-wrapper">
          <h3>Registered Users</h3>

          {users.length === 0 ? (
            <p>No users found.</p>
          ) : (
            <table className="admin-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Phone</th>
                  <th>Role</th>
                  <th>Account</th>
                  <th>Actions</th>
                </tr>
              </thead>

              <tbody>
                {users.map((user) => (
                  <tr key={user.id}>
                    <td>{user.id}</td>
                    <td>{user.fullName}</td>
                    <td>{user.email}</td>
                    <td>{user.phone || "—"}</td>
                    <td>{getRoleName(user.role)}</td>
                    <td>
                      <span
                        className={`status-badge ${
                          user.enabled ? "delivered" : "rejected"
                        }`}
                      >
                        {user.enabled ? "Enabled" : "Disabled"}
                      </span>
                    </td>
                    <td>
                      <div className="card-actions">
                        <button onClick={() => handleToggleUser(user)}>
                          {user.enabled ? "Disable" : "Enable"}
                        </button>

                        <button
                          className="danger-button"
                          onClick={() => handleDeleteUser(user)}
                        >
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      {activeTab === "Products" && (
        <div className="admin-table-wrapper">
          <h3>Marketplace Products</h3>

          {products.length === 0 ? (
            <p>No products found.</p>
          ) : (
            <table className="admin-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Product</th>
                  <th>Category</th>
                  <th>Quantity</th>
                  <th>Price / Unit</th>
                  <th>Location</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>

              <tbody>
                {products.map((product) => (
                  <tr key={getProductId(product)}>
                    <td>{getProductId(product)}</td>
                    <td>{getProductName(product)}</td>
                    <td>{product.category || "—"}</td>
                    <td>
                      {product.quantity} {product.unit || ""}
                    </td>
                    <td>{formatPrice(product.pricePerUnit)}</td>
                    <td>{product.location || "—"}</td>
                    <td>{product.status || "—"}</td>
                    <td>
                      <button
                        className="danger-button"
                        onClick={() => handleDeleteProduct(product)}
                      >
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      {activeTab === "Orders" && (
        <div className="admin-table-wrapper">
          <h3>Marketplace Orders</h3>

          {orders.length === 0 ? (
            <p>No orders found.</p>
          ) : (
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Order ID</th>
                  <th>Product</th>
                  <th>Buyer</th>
                  <th>Farmer</th>
                  <th>Quantity</th>
                  <th>Total</th>
                  <th>Status</th>
                  <th>Delivery Address</th>
                </tr>
              </thead>

              <tbody>
                {orders.map((order) => (
                  <tr key={getOrderId(order)}>
                    <td>{getOrderId(order)}</td>
                    <td>
                      {order.productName ||
                        order.product?.productName ||
                        "Harvest Order"}
                    </td>
                    <td>
                      {order.buyerName || order.buyer?.fullName || "Buyer"}
                    </td>
                    <td>
                      {order.farmerName || order.farmer?.fullName || "Farmer"}
                    </td>
                    <td>
                      {order.quantity} {order.unit || ""}
                    </td>
                    <td>{formatPrice(order.totalPrice)}</td>
                    <td>
                      <span
                        className={`status-badge ${getStatus(order).toLowerCase()}`}
                      >
                        {getStatus(order)}
                      </span>
                    </td>
                    <td>{order.deliveryAddress || "—"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <p className="disclaimer">
        Administrator data is loaded from protected Spring Boot APIs.
        User management, product management, and monitoring are restricted
        to accounts with the ADMIN role.
      </p>
    </section>
  );

}
