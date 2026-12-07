FROM node:24-slim AS frontend-build
WORKDIR /app
COPY package.json package-lock.json ./
COPY e2e/package.json e2e/
RUN npm ci
COPY nx.json tsconfig.base.json ./
COPY frontend frontend
RUN NX_DAEMON=false npx nx build frontend

FROM python:3.13-slim AS app
COPY --from=ghcr.io/astral-sh/uv:0.13 /uv /usr/local/bin/uv
WORKDIR /app
ENV UV_LINK_MODE=copy UV_PYTHON_DOWNLOADS=never
COPY pyproject.toml uv.lock ./
COPY agent/pyproject.toml agent/
COPY backend/pyproject.toml backend/
COPY tools/pyproject.toml tools/
RUN uv sync --frozen --no-dev --package backend --no-install-workspace
COPY agent/src agent/src
COPY backend/src backend/src
RUN uv sync --frozen --no-dev --package backend
COPY --from=frontend-build /app/dist/frontend/browser frontend-dist
ENV FRONTEND_DIST=/app/frontend-dist
ENV DATABASE_PATH=/workspace/newspaper-router.db
RUN mkdir /workspace
EXPOSE 8000
CMD ["uv", "run", "--no-sync", "uvicorn", "backend.main:app", "--host", "0.0.0.0", "--port", "8000", "--forwarded-allow-ips", "*"]
