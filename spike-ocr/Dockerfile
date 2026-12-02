FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY main.py ocr_parse.py ./
# Versi = hash commit git terakhir yang mengubah kode server (dikirim lewat --build-arg VERSI=...)
ARG VERSI=dev
ENV VERSI=$VERSI
# Jalan sebagai user biasa, bukan root
RUN useradd --create-home appuser
USER appuser
EXPOSE 8000
CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000", "--proxy-headers", "--forwarded-allow-ips", "*"]
