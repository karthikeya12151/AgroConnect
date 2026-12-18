# AgroConnect Frontend

React + Vite frontend for AgroConnect, integrated with the Spring Boot REST backend.

## Run locally

1. Start the Spring Boot backend on `http://localhost:8080`.
2. Open PowerShell in this `frontend` folder.
3. Install packages (first run only):
   ```powershell
   npm install
   ```
4. Start the frontend:
   ```powershell
   npm run dev
   ```
5. Open the Vite URL shown in the terminal (normally `http://localhost:5173`).

## Backend API integration

The API client is in `src/api.js`. It uses `VITE_API_BASE_URL` (default `http://localhost:8080`) and automatically sends the saved JWT as a Bearer token.

Connected endpoints:
- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/products`
- `POST /api/products` (farmer account required)

Login and registration use the Spring Boot API. Product listings are loaded from the backend, and the farmer's listing form submits to the backend instead of keeping new data only in React state.

To use a different backend URL, create a `.env` file in this folder:
```env
VITE_API_BASE_URL=http://localhost:8080
```

## Backend CORS

The Spring Boot backend must allow the frontend origin `http://localhost:5173` (and optionally `http://localhost:5174` if Vite chooses another port) for API requests. Keep authentication enabled for protected endpoints; the frontend sends the JWT in the `Authorization: Bearer ...` header.

## Features still using frontend-only demo logic

Soil/crop recommendations, fertilizer guidance, crop disease image analysis, nearby distance filtering, and AI assistant content are currently client-side/demo features. Crop disease analysis and AI responses need separate backend services to become real AI functionality.
