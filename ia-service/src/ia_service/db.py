"""Conexión con el esquema `ia` de PostgreSQL."""

import logging
import os
from functools import lru_cache

from sqlalchemy import URL, Engine, create_engine, text
from sqlalchemy.exc import SQLAlchemyError

logger = logging.getLogger(__name__)


def url_bd() -> URL:
    password = os.environ.get("IA_DB_PASSWORD")
    if not password:
        raise RuntimeError("Falta la variable de entorno IA_DB_PASSWORD")
    return URL.create(
        "postgresql+psycopg",
        username=os.environ.get("DB_USER", "ia"),
        password=password,
        host=os.environ.get("DB_HOST", "localhost"),
        port=int(os.environ.get("DB_PORT", "5432")),
        database=os.environ.get("DB_NAME", "tramia"),
    )


@lru_cache
def motor() -> Engine:
    return create_engine(url_bd(), pool_pre_ping=True, connect_args={"connect_timeout": 2})


def base_de_datos_disponible() -> bool:
    try:
        with motor().connect() as conexion:
            conexion.execute(text("SELECT 1"))
    except SQLAlchemyError as error:
        logger.warning("Base de datos no disponible: %s", type(error).__name__)
        return False
    return True
