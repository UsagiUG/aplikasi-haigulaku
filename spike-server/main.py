"""HaiGulaKu v2 - spike server: verifikasi Google ID token.

Endpoint:
  GET  /health       -> cek server hidup
  GET  /             -> halaman uji "Sign in with Google" (buka dari HP)
  POST /auth/google  -> body {"id_token": "..."}; balas sub + email jika token sah
"""
import html
import logging
import os

from fastapi import FastAPI, HTTPException
from fastapi.responses import HTMLResponse
from google.auth.transport import requests as google_requests
from google.oauth2 import id_token
from pydantic import BaseModel, Field

GOOGLE_CLIENT_ID = os.environ.get("GOOGLE_CLIENT_ID", "").strip()

log = logging.getLogger("uvicorn.error")
app = FastAPI(title="HaiGulaKu spike", docs_url=None, redoc_url=None)
_google_request = google_requests.Request()


class TokenIn(BaseModel):
    # ID token Google biasanya ~1-2 KB; batasi agar input aneh ditolak.
    id_token: str = Field(min_length=20, max_length=4096)


@app.get("/health")
def health():
    return {"status": "ok", "client_id_set": bool(GOOGLE_CLIENT_ID)}


@app.post("/auth/google")
def auth_google(body: TokenIn):
    if not GOOGLE_CLIENT_ID:
        raise HTTPException(503, "GOOGLE_CLIENT_ID belum diset di server")
    try:
        # Memeriksa tanda tangan (kunci publik Google), masa berlaku,
        # issuer (accounts.google.com) dan audience == GOOGLE_CLIENT_ID.
        claims = id_token.verify_oauth2_token(
            body.id_token, _google_request, GOOGLE_CLIENT_ID, clock_skew_in_seconds=10
        )
    except ValueError as e:
        # Jangan pernah log token-nya, cukup alasannya.
        log.info("token ditolak: %s", e)
        raise HTTPException(401, "ID token tidak sah")
    if not claims.get("email_verified"):
        raise HTTPException(401, "Email Google belum terverifikasi")
    return {"sub": claims["sub"], "email": claims.get("email"), "name": claims.get("name")}


PAGE = """<!doctype html>
<html lang="id"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>HaiGulaKu spike</title>
<script src="https://accounts.google.com/gsi/client" async></script>
<style>body{font-family:sans-serif;margin:24px;max-width:600px}pre{background:#eee;padding:12px;white-space:pre-wrap;word-break:break-all}</style>
</head><body>
<h2>Uji login Google ke server</h2>
<div id="g_id_onload" data-client_id="__CID__" data-callback="onCred" data-auto_prompt="false"></div>
<div class="g_id_signin" data-type="standard"></div>
<p>Hasil dari server:</p><pre id="out">(belum login)</pre>
<script>
async function onCred(resp) {
  const out = document.getElementById('out');
  out.textContent = 'mengirim token ke server...';
  const r = await fetch('/auth/google', {method: 'POST',
    headers: {'Content-Type': 'application/json'},
    body: JSON.stringify({id_token: resp.credential})});
  out.textContent = 'HTTP ' + r.status + '\\n' + JSON.stringify(await r.json(), null, 2);
}
</script>
</body></html>"""


@app.get("/", response_class=HTMLResponse)
def index():
    if not GOOGLE_CLIENT_ID:
        return HTMLResponse("<p>Server hidup. GOOGLE_CLIENT_ID belum diset.</p>")
    return HTMLResponse(PAGE.replace("__CID__", html.escape(GOOGLE_CLIENT_ID)))
