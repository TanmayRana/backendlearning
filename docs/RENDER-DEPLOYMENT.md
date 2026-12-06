# Complete Guide: Build Docker Image for Docker Hub (`tanmayrana`) & Deploy to Render

For the supported Compose deployment, including PostgreSQL and OIDC configuration, see the [Compose deployment guide](COMPOSE-DEPLOYMENT.md). This document describes an earlier Render setup.

This step-by-step guide covers:
1. **Building & Tagging** the Docker image under your Docker Hub account `tanmayrana`.
2. **Pushing** the image to Docker Hub (`tanmayrana/backend-learning`).
3. **Deploying** the application as a Web Service on **Render** with MySQL & Redis.

---

## 1. Prerequisites
- Docker Desktop installed and running.
- A Docker Hub account with username: **`tanmayrana`**.
- A [Render](https://render.com) account.

---

## 2. Build & Push to Docker Hub (`tanmayrana`)

Open PowerShell or terminal in your project root (`D:\Sprint Boot\backendLearning\backendLearning`):

### Step 2.1: Log in to Docker Hub
```bash
docker login -u tanmayrana
```
*(Enter your Docker Hub password or Personal Access Token when prompted)*

### Step 2.2: Build the Multi-Stage Image
Build the image with target platform `linux/amd64` (required for Render / cloud Linux servers):
```bash
docker build --platform linux/amd64 -t tanmayrana/backend-learning:v1.0.0 -t tanmayrana/backend-learning:latest .
```

### Step 2.3: Test Locally (Optional verification)
```bash
docker run -d -p 8080:8080 --name test-api tanmayrana/backend-learning:latest
docker logs -f test-api
docker rm -f test-api
```

### Step 2.4: Push to Docker Hub
```bash
docker push tanmayrana/backend-learning:v1.0.0
docker push tanmayrana/backend-learning:latest
```

---

## 3. Deploy to Render (Step-by-Step)

On Render, a complete web application requires 3 services:
1. **Managed Redis** (or Upstash Redis)
2. **Managed MySQL** (Render MySQL, Aiven, or PlanetScale)
3. **The Web Service** (`tanmayrana/backend-learning:latest`)

---

### Step 3.1: Create Redis on Render
1. In your Render Dashboard, click **New +** -> **Redis**.
2. Give it a name: `backend-redis`.
3. Select region: (e.g. `Singapore` or `Frankfurt`).
4. Click **Create Redis**.
5. Copy the **Internal Redis URL** or host/port/password (e.g., `redis://default:password@red-xxxx:6379`).

---

### Step 3.2: Create MySQL on Render / Cloud
*(Note: If using Render's new managed PostgreSQL/MySQL or an external free MySQL like Aiven / Railway / TiDB):*
1. Obtain your MySQL connection details:
   - `DB_HOST`
   - `DB_PORT` (typically `3306`)
   - `DB_NAME` (`backend_learning`)
   - `DB_USERNAME`
   - `DB_PASSWORD`

---

### Step 3.3: Deploy your Docker Image as a Web Service
1. In Render Dashboard, click **New +** -> **Web Service**.
2. Select **"Deploy an existing image from a registry"**.
3. In the **Image URL** field, enter:
   ```text
   docker.io/tanmayrana/backend-learning:latest
   ```
4. Name your service: `backend-learning-api`.
5. Choose your plan (Free or Starter).
6. Under **Environment Variables**, add the following keys:

| Key | Value | Description |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` | Activates production JSON logging & Redis |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://db.example.com:5432/backend_learning?sslmode=verify-full` | Neon DB JDBC URL |
| `SPRING_DATASOURCE_USERNAME` | `<postgres-application-role>` | Neon DB Username |
| `SPRING_DATASOURCE_PASSWORD` | `<database-secret>` | Neon DB Password |
| `REDIS_HOST` | `redis.example.com` | e.g., `red-xxxx` from Render Redis |
| `REDIS_PORT` | `6379` | Redis Port |
| `REDIS_PASSWORD` | `<redis-secret>` | Redis Password (if set) |

*(Note: Render automatically sets the `PORT` environment variable. Spring Boot's `application.yaml` is now configured to listen to `${PORT:8080}` automatically.)*

7. Click **Create Web Service**.

---

## 4. Verification on Render

Once Render reports **"Service is live"**:
- **Swagger Documentation**: `https://<your-service-name>.onrender.com/swagger-ui/index.html`
- **API Test**: `https://<your-service-name>.onrender.com/api/v1/customers`
- Check Render's **Logs** tab: You will see structured JSON logs with `requestId`, `traceId`, and Flyway migrations executing automatically.
