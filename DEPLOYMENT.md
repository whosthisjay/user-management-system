# $0 Free Resume Deployment Guide (No Credit Card Required)

Deploy the entire full-stack application (`frontend/`, `backend/`, **MySQL**, and **Redis**) for **$0** using:

- **MySQL Database:** [TiDB Cloud (Starter)](https://tidbcloud.com/) — Free 5 GiB, MySQL-compatible, no credit card
- **Redis Cache:** [Upstash](https://upstash.com/) — Free serverless Redis (`10,000` commands/day), no credit card
- **Backend API (`backend/`):** [Render](https://render.com/) — Free Docker Web Service (750 hrs/month), no credit card
- **Frontend UI (`frontend/`):** [Vercel](https://vercel.com/) — Free Angular SPA hosting, no credit card

---

## Step 1: Push Project to GitHub
Push the `MyDummyProject/` repository (containing `backend/` and `frontend/`) to a GitHub repository.

---

## Step 2: Create Free MySQL Database on TiDB Cloud
1. Sign in to **TiDB Cloud** (no credit card required) and create a **Serverless (Starter)** cluster.
2. Create a database named `demo_db` (or run `CREATE DATABASE IF NOT EXISTS demo_db;` in the TiDB SQL Editor).
3. Click **Connect** → copy your **Host** (port `4000`), **Username**, and **Password**.
4. Your JDBC URL will look like:
   ```text
   jdbc:mysql://<TIDB_HOST>:4000/demo_db?useSSL=true&requireSSL=true&serverTimezone=UTC
   ```

---

## Step 3: Create Free Redis Cache on Upstash
1. Sign in to **Upstash** (no credit card required) and create a **Free** Redis database.
2. From the database details page, copy:
   - **Endpoint** (`SPRING_DATA_REDIS_HOST`)
   - **Port** (`SPRING_DATA_REDIS_PORT`, usually `6379`)
   - **Password** (`SPRING_DATA_REDIS_PASSWORD`)

---

## Step 4: Deploy Backend (`backend/`) on Render
1. Sign in to **Render** with GitHub → **New + → Web Service**.
2. Connect your repository and configure:
   - **Root Directory:** `backend`
   - **Language / Runtime:** `Docker` (Render automatically uses `backend/Dockerfile`)
   - **Instance Type:** `Free`
   - **Health Check Path:** `/v3/api-docs`
3. Add **Environment Variables**:
   - `SPRING_DATASOURCE_URL` = `jdbc:mysql://<TIDB_HOST>:4000/demo_db?useSSL=true&requireSSL=true&serverTimezone=UTC`
   - `SPRING_DATASOURCE_USERNAME` = `<TIDB_USERNAME>`
   - `SPRING_DATASOURCE_PASSWORD` = `<TIDB_PASSWORD>`
   - `SPRING_DATA_REDIS_HOST` = `<UPSTASH_HOST>`
   - `SPRING_DATA_REDIS_PORT` = `<UPSTASH_PORT>`
   - `SPRING_DATA_REDIS_PASSWORD` = `<UPSTASH_PASSWORD>`
   - `SPRING_DATA_REDIS_SSL_ENABLED` = `true`
   - `SPRING_CACHE_TYPE` = `redis`
   - `JWT_SECRET` = `<your-own-base64-secret-at-least-32-bytes>`
   - `CORS_ALLOWED_ORIGINS` = `https://<your-vercel-app>.vercel.app,http://localhost:4200` *(update after Step 5)*
4. Deploy and copy your Render URL (e.g., `https://userhub-api.onrender.com`).
5. Verify Swagger UI at `https://<your-render-app>.onrender.com/swagger-ui.html`.

---

## Step 5: Deploy Frontend (`frontend/`) on Vercel
1. Open [frontend/vercel.json](frontend/vercel.json) and replace `YOUR_RENDER_APP.onrender.com` with your actual Render backend hostname:
   ```json
   {
     "rewrites": [
       {
         "source": "/api/(.*)",
         "destination": "https://userhub-api.onrender.com/api/$1"
       },
       {
         "source": "/(.*)",
         "destination": "/index.html"
       }
     ]
   }
   ```
2. Commit and push that change to GitHub.
3. Sign in to **Vercel** with GitHub → **Add New → Project**.
4. Configure:
   - **Root Directory:** `frontend`
   - **Framework Preset:** `Angular`
   - **Build Command:** `npm run build`
   - **Output Directory:** `dist/user-management-ui/browser`
5. Deploy and copy your live URL (e.g., `https://userhub-ui.vercel.app`).
6. Go back to **Render → Environment** and set `CORS_ALLOWED_ORIGINS` to include `https://userhub-ui.vercel.app`.

---

## Resume Tip (Cold Starts)
Render's free tier sleeps after **15 minutes of inactivity**, so the very first request after idle takes ~45–60 seconds to wake the JVM container. Mention this clearly in your GitHub README, or set up a free ping monitor (such as UptimeRobot) on `https://<your-render-app>.onrender.com/v3/api-docs` during active interview weeks.
