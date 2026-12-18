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
- `POST /api/products` (farmer account required; accepts up to five JPG/PNG photos and up to ten user-defined listing details)

Login and registration use the Spring Boot API. Product listings are loaded from the backend, and the farmer's listing form submits to the backend instead of keeping new data only in React state.
Create test accounts through **Register** and enter listing, chat, and crop-analysis inputs directly in the application. Farmers can add and remove optional product detail fields while creating a listing; those details are saved with the product and shown to buyers.

To use a different backend URL, create a `.env` file in this folder:
```env
VITE_API_BASE_URL=http://localhost:8080
```

## OpenAI farming assistant

The backend provides authenticated `/api/ai/chat` and
`/api/ai/disease-detection` endpoints using OpenAI's Responses API. Set the
provider key in the same PowerShell window used to start the backend:

```powershell
$env:OPENAI_API_KEY = "your-openai-api-key"
.\mvnw.cmd spring-boot:run
```

The default model is `gpt-4.1-mini` for chat and crop-photo analysis. Override
it with the `OPENAI_MODEL` environment variable. Never put the real API key in
frontend code, source control, or a committed environment file. Crop photos
submitted for analysis are sent to OpenAI; do not upload sensitive images.
Generated crop-health guidance is preliminary and should be checked with a
local agricultural expert.

Harvest photos are stored in an `uploads` directory relative to the backend's
working directory by default. Set `AGROCONNECT_UPLOADS_DIRECTORY` to a writable
persistent directory when deploying the backend. Each photo is limited to 5 MB.

## Backend CORS

The Spring Boot backend must allow the frontend origin `http://localhost:5173` (and optionally `http://localhost:5174` if Vite chooses another port) for API requests. Keep authentication enabled for protected endpoints; the frontend sends the JWT in the `Authorization: Bearer ...` header.

## Features with sample or local logic

Soil and fertilizer recommendations are general reference examples. The nearby
crop finder filters currently loaded product listings by location text; it does
not calculate geographic distance. AI chat and crop-photo analysis require an
OpenAI API key configured on the backend.
