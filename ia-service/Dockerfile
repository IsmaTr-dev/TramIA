FROM ghcr.io/astral-sh/uv:0.13.9 AS uv

FROM python:3.14-slim
COPY --from=uv /uv /usr/local/bin/uv
WORKDIR /app
ENV UV_COMPILE_BYTECODE=1 UV_PYTHON_DOWNLOADS=never
COPY pyproject.toml uv.lock .python-version ./
RUN uv sync --frozen --no-dev --no-install-project
COPY src ./src
COPY migrations ./migrations
COPY alembic.ini ./
RUN uv sync --frozen --no-dev
# El directorio de sesiones debe existir con su dueño antes de montar el volumen
RUN useradd --system --create-home app && mkdir -p /home/app/.claude && chown app /home/app/.claude
USER app
EXPOSE 8000
CMD ["sh", "-c", ".venv/bin/alembic upgrade head && exec .venv/bin/uvicorn ia_service.main:app --host 0.0.0.0 --port 8000"]
