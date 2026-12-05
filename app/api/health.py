"""Unauthenticated health endpoint for uptime monitors and load balancers."""

from datetime import datetime, timezone

from flask import Blueprint, jsonify
from sqlalchemy import text

from app.extensions import db, limiter

health_api = Blueprint('health_api', __name__)


@health_api.route('', methods=['GET'])
@limiter.exempt
def health():
    """Return service and database health without exposing configuration.
    ---
    tags:
      - Health
    responses:
      200:
        description: Service and database are healthy
      503:
        description: Database check failed
    """
    database_ok = True
    try:
        db.session.execute(text('SELECT 1'))
    except Exception:
        database_ok = False
        db.session.rollback()

    payload = {
        'status': 'ok' if database_ok else 'degraded',
        'service': 'FinanceTrack',
        'database': 'ok' if database_ok else 'error',
        'time': datetime.now(timezone.utc).isoformat(),
    }
    return jsonify(payload), 200 if database_ok else 503
