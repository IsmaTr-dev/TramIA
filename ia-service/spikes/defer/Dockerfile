FROM ghcr.io/astral-sh/uv:0.13.9 AS uv

FROM python:3.14-slim
COPY --from=uv /uv /usr/local/bin/uv
WORKDIR /app
ENV UV_PYTHON_DOWNLOADS=never
COPY pyproject.toml uv.lock ./
RUN uv sync --frozen --no-dev
COPY agente.py guardia.py ./
RUN useradd --system --create-home app && mkdir /datos && chown app /datos
USER app
ENV PATH=/app/.venv/bin:$PATH
