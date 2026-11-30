FROM python:3.12-alpine

WORKDIR /app
COPY app.py /app/app.py

ENV DUDUK_DATA_DIR=/data \
    DUDUK_PORT=18420 \
    DUDUK_REFEREE="AHMET GÖKALP GÖKSU" \
    DUDUK_POLL_SECONDS=1800 \
    PYTHONUNBUFFERED=1

VOLUME ["/data"]
EXPOSE 18420

CMD ["python3", "/app/app.py"]
