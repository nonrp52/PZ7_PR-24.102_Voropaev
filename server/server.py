"""Local REST API for the Android emulator."""
import hashlib
import hmac
import json
import re
import secrets
import sqlite3
from datetime import date, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

DB = Path(__file__).with_name("gametime.sqlite3")


def password_digest(password, salt):
    return hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 200_000)


def dispatch(db, path, body, authorization):
    if path == "/api/games":
        token = authorization.removeprefix("Bearer ") if authorization.startswith("Bearer ") else ""
        session = db.execute("SELECT email FROM sessions WHERE token = ?", (token,)).fetchone()
        if session is None:
            return 401, {"error": "Войдите в аккаунт."}
        name = body.get("name", "")
        if not isinstance(name, str) or not name.strip():
            return 400, {"error": "Введите название игры."}
        try:
            day = date.fromisoformat(body.get("date", ""))
            start = time.fromisoformat(body.get("time", ""))
        except (ValueError, TypeError):
            return 400, {"error": "Проверьте дату и время."}
        result = db.execute(
            "INSERT INTO games(email, name, day, start) VALUES (?, ?, ?, ?)",
            (session[0], name.strip(), day.isoformat(), start.isoformat()),
        )
        return 201, {"id": result.lastrowid}

    if path not in ("/api/register", "/api/login"):
        return 404, {"error": "Адрес не найден."}
    email, password = body.get("email"), body.get("password")
    if not isinstance(email, str) or not re.fullmatch(r"[a-z0-9]+@[a-z0-9]+\.ru", email):
        return 400, {"error": "Некорректный адрес email."}
    if not isinstance(password, str) or not 6 <= len(password) <= 256:
        return 400, {"error": "Пароль должен содержать от 6 до 256 символов."}

    if path == "/api/register":
        salt = secrets.token_bytes(16)
        try:
            db.execute("INSERT INTO users VALUES (?, ?, ?)", (email, salt, password_digest(password, salt)))
        except sqlite3.IntegrityError:
            return 409, {"error": "Этот email уже зарегистрирован."}
    else:
        account = db.execute("SELECT salt, digest FROM users WHERE email = ?", (email,)).fetchone()
        if account is None or not hmac.compare_digest(account[1], password_digest(password, account[0])):
            return 401, {"error": "Проверьте email и пароль."}

    token = secrets.token_urlsafe(32)
    db.execute("INSERT INTO sessions VALUES (?, ?)", (token, email))
    return (201 if path == "/api/register" else 200), {"token": token}


class Handler(BaseHTTPRequestHandler):
    def do_POST(self):
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if not 0 < length <= 16384:
                raise ValueError
            body = json.loads(self.rfile.read(length))
            if not isinstance(body, dict):
                raise ValueError
        except ValueError:
            status, response = 400, {"error": "Некорректное тело запроса."}
        else:
            db = sqlite3.connect(DB)
            try:
                with db:
                    status, response = dispatch(db, self.path, body, self.headers.get("Authorization", ""))
            finally:
                db.close()
        payload = json.dumps(response, ensure_ascii=False).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        self.wfile.write(payload)


def main():
    with sqlite3.connect(DB) as db:
        db.executescript("""
            CREATE TABLE IF NOT EXISTS users(email TEXT PRIMARY KEY, salt BLOB NOT NULL, digest BLOB NOT NULL);
            CREATE TABLE IF NOT EXISTS sessions(token TEXT PRIMARY KEY, email TEXT NOT NULL);
            CREATE TABLE IF NOT EXISTS games(id INTEGER PRIMARY KEY, email TEXT NOT NULL,
                name TEXT NOT NULL, day TEXT NOT NULL, start TEXT NOT NULL);
        """)
    with ThreadingHTTPServer(("127.0.0.1", 8765), Handler) as server:
        print("GaameTime API: http://127.0.0.1:8765/api", flush=True)
        server.serve_forever()


if __name__ == "__main__":
    main()
