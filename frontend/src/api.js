
import axios from "axios";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8080",
  headers: {
    "Content-Type": "application/json",
  },
});

// Attach JWT token automatically
api.interceptors.request.use((config) => {
  const token = localStorage.getItem("agroconnect_token");

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

// Handle API errors centrally
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem("agroconnect_token");
      localStorage.removeItem("agroconnect_user");
    }

    return Promise.reject(error);
  }
);

// AUTH
export const loginUser = (credentials) =>
  api.post("/api/auth/login", credentials);

export const registerUser = (userData) =>
  api.post("/api/auth/register", userData);

// AI ASSISTANT
export const askAgroAI = (question, history = []) =>
  api.post("/api/ai/chat", { question, history });

export const analyzeCropHealth = ({ crop, symptoms, image }) => {
  const formData = new FormData();
  formData.append("crop", crop);
  formData.append("symptoms", symptoms);
  if (image) formData.append("image", image);

  return api.post("/api/ai/disease-detection", formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
};

// PRODUCTS / HARVEST
export const getProducts = () =>
  api.get("/api/products");

export const getProductById = (id) =>
  api.get(`/api/products/${id}`);

export const createProduct = (productData, images = []) => {
  const formData = new FormData();
  formData.append(
    "product",
    new Blob([JSON.stringify(productData)], { type: "application/json" })
  );
  images.forEach((image) => formData.append("images", image));

  return api.post("/api/products", formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
};

export const updateProduct = (id, productData) =>
  api.put(`/api/products/${id}`, productData);

export const deleteProduct = (id) =>
  api.delete(`/api/products/${id}`);

export const getMyProducts = () =>
  api.get("/api/products/my-products");

// ORDERS
export const createOrder = (orderData) =>
  api.post("/api/orders", orderData);

export const getMyOrders = () =>
  api.get("/api/orders/my-orders");

export const getReceivedOrders = () =>
  api.get("/api/orders/received");

export const getOrderById = (id) =>
  api.get(`/api/orders/${id}`);

export const updateOrderStatus = (id, status) =>
  api.patch(`/api/orders/${id}/status`, null, {
    params: { status },
  });

// FARMS
export const getMyFarms = () =>
  api.get("/api/farms");

export const createFarm = (farmData) =>
  api.post("/api/farms", farmData);

export const updateFarm = (id, farmData) =>
  api.put(`/api/farms/${id}`, farmData);

export const deleteFarm = (id) =>
  api.delete(`/api/farms/${id}`);

// ADMIN DASHBOARD
export const getAdminDashboardStats = () =>
  api.get("/api/admin/dashboard/stats");

// ADMIN USERS
export const getAllUsers = () =>
  api.get("/api/admin/users");

export const getUserById = (id) =>
  api.get(`/api/admin/users/${id}`);

export const updateUserStatus = (id, enabled) =>
  api.patch(`/api/admin/users/${id}/status`, null, {
    params: { enabled },
  });

export const deleteAdminUser = (id) =>
  api.delete(`/api/admin/users/${id}`);

// ADMIN PRODUCTS
export const getAdminProducts = () =>
  api.get("/api/admin/products");

export const deleteAdminProduct = (id) =>
  api.delete(`/api/admin/products/${id}`);

// ADMIN ORDERS
export const getAdminOrders = () =>
  api.get("/api/admin/orders");

export default api;
