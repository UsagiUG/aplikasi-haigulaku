FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY main.py db.py model.py ./
# Jalan sebagai user biasa, bukan root
RUN useradd --create-home appuser
USER appuser
# SQLite hanya untuk spike: file ini HILANG saat container restart atau deploy ulang (lihat HASIL.md)
ENV SYNC_DB_PATH=/tmp/sync.db
EXPOSE 8000
CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000", "--proxy-headers", "--forwarded-allow-ips", "*"]
