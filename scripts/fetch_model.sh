#!/usr/bin/env bash
# Pobiera model detekcji obiektów (COCO, EfficientDet-Lite0) używany do rozpoznania telefonu w celowniku.
set -euo pipefail
cd "$(dirname "$0")/.."
OUT=app/src/main/assets/efficientdet_lite0.tflite
[ -s "$OUT" ] && { echo "Model już jest: $OUT"; exit 0; }
mkdir -p "$(dirname "$OUT")"
curl -sSfL -o "$OUT" https://storage.googleapis.com/mediapipe-models/object_detector/efficientdet_lite0/float32/1/efficientdet_lite0.tflite
echo "Pobrano: $OUT"
