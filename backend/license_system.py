import os
import sqlite3
import secrets
import hashlib
import hmac

from datetime import datetime, timedelta, timezone
from typing import Literal

from fastapi import APIRouter, HTTPException, Header
from pydantic import BaseModel, Field


router = APIRouter(tags=["License"])

DB_PATH = os.getenv("LICENSE_DB_PATH", "license_database.db")


def get_db():
    connection = sqlite3.connect(DB_PATH)
    connection.row_factory = sqlite3.Row
    return connection


def initialize_database():
    with get_db() as db:
        db.execute("""
            CREATE TABLE IF NOT EXISTS licenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                key_hash TEXT UNIQUE NOT NULL,
                plan TEXT NOT NULL,
                duration_days INTEGER NOT NULL,
                status TEXT NOT NULL DEFAULT 'unused',
                created_at TEXT NOT NULL,
                activated_at TEXT,
                expires_at TEXT
            )
        """)
        db.commit()


initialize_database()


def hash_key(key: str) -> str:
    return hashlib.sha256(key.encode("utf-8")).hexdigest()


def check_admin_key(admin_key: str):
    expected = os.getenv("LICENSE_ADMIN_KEY")

    if not expected:
        raise HTTPException(
            status_code=503,
            detail="LICENSE_ADMIN_KEY is not configured"
        )

    if not hmac.compare_digest(admin_key, expected):
        raise HTTPException(
            status_code=401,
            detail="Invalid admin key"
        )


class CreateLicenseRequest(BaseModel):
    plan: Literal["PROFESSIONAL", "PREMIUM"]
    duration_days: int = Field(gt=0, le=3650)


class ActivateLicenseRequest(BaseModel):
    license_key: str = Field(min_length=10, max_length=100)


class LicenseResponse(BaseModel):
    status: str
    plan: str
    activated_at: str | None = None
    expires_at: str | None = None
    remaining_days: int = 0


@router.get("/license/health")
def license_health():
    return {
        "status": "online",
        "service": "PISETH License System"
    }


@router.post("/license/admin/create")
def create_license(
    request: CreateLicenseRequest,
    x_admin_key: str = Header(default="")
):
    check_admin_key(x_admin_key)

    license_key = "PIS-" + secrets.token_urlsafe(24)
    now = datetime.now(timezone.utc).isoformat()

    with get_db() as db:
        db.execute(
            """
            INSERT INTO licenses
            (key_hash, plan, duration_days, status, created_at)
            VALUES (?, ?, ?, 'unused', ?)
            """,
            (
                hash_key(license_key),
                request.plan,
                request.duration_days,
                now
            )
        )
        db.commit()

    return {
        "status": "success",
        "license_key": license_key,
        "plan": request.plan,
        "duration_days": request.duration_days
    }


@router.post("/license/activate", response_model=LicenseResponse)
def activate_license(request: ActivateLicenseRequest):

    key_hash = hash_key(request.license_key.strip())

    with get_db() as db:
        license_data = db.execute(
            "SELECT * FROM licenses WHERE key_hash = ?",
            (key_hash,)
        ).fetchone()

        if license_data is None:
            raise HTTPException(
                status_code=404,
                detail="License key not found"
            )

        if license_data["status"] != "unused":
            raise HTTPException(
                status_code=409,
                detail="License has already been used"
            )

        now = datetime.now(timezone.utc)
        expiry = now + timedelta(
            days=license_data["duration_days"]
        )

        db.execute(
            """
            UPDATE licenses
            SET status = 'active',
                activated_at = ?,
                expires_at = ?
            WHERE key_hash = ?
            """,
            (
                now.isoformat(),
                expiry.isoformat(),
                key_hash
            )
        )
        db.commit()

    return LicenseResponse(
        status="active",
        plan=license_data["plan"],
        activated_at=now.isoformat(),
        expires_at=expiry.isoformat(),
        remaining_days=license_data["duration_days"]
    )


@router.get("/license/status", response_model=LicenseResponse)
def check_license_status(
    license_key: str
):
    key_hash = hash_key(license_key.strip())

    with get_db() as db:
        license_data = db.execute(
            "SELECT * FROM licenses WHERE key_hash = ?",
            (key_hash,)
        ).fetchone()

    if license_data is None:
        raise HTTPException(
            status_code=404,
            detail="License key not found"
        )

    if license_data["status"] == "unused":
        return LicenseResponse(
            status="unused",
            plan=license_data["plan"]
        )

    expiry = datetime.fromisoformat(
        license_data["expires_at"]
    )

    now = datetime.now(timezone.utc)

    if expiry <= now:
        return LicenseResponse(
            status="expired",
            plan=license_data["plan"],
            activated_at=license_data["activated_at"],
            expires_at=license_data["expires_at"],
            remaining_days=0
        )

    remaining = (expiry - now).days
    if (expiry - now).seconds > 0:
        remaining += 1

    return LicenseResponse(
        status="active",
        plan=license_data["plan"],
        activated_at=license_data["activated_at"],
        expires_at=license_data["expires_at"],
        remaining_days=remaining
    )

