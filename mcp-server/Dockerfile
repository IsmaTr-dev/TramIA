FROM ghcr.io/astral-sh/uv:0.13.9 AS uv

FROM python:3.14-slim
COPY --from=uv /uv /usr/local/bin/uv
WORKDIR /app
ENV UV_COMPILE_BYTECODE=1 UV_PYTHON_DOWNLOADS=never
COPY pyproject.toml uv.lock .python-version ./
RUN uv sync --frozen --no-dev --no-install-project
COPY src ./src
RUN uv sync --frozen --no-dev
RUN useradd --system app
USER app
EXPOSE 8001
CMD [".venv/bin/uvicorn", "--factory", "mcp_server.server:crear_app", "--host", "0.0.0.0", "--port", "8001"]
