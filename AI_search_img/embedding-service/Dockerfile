FROM python:3.12-slim
ENV PYTHONUNBUFFERED=1 PIP_NO_CACHE_DIR=1 HF_HOME=/models
WORKDIR /app
RUN pip install torch torchvision --index-url https://download.pytorch.org/whl/cpu
COPY requirements.txt .
RUN pip install -r requirements.txt
# Tải sẵn model CLIP (~350MB) lúc build để lúc chạy không phải tải
RUN python -c "import open_clip; open_clip.create_model_and_transforms('ViT-B-32', pretrained='openai', force_quick_gelu=True)"
COPY . .
EXPOSE 8082
# Mặc định chạy API; service worker ghi đè bằng: python -m worker.main
CMD ["uvicorn", "api.main:app", "--host", "0.0.0.0", "--port", "8082"]
