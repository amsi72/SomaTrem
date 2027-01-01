# Modelos Neurais TFLite Embutidos (100% Offline)

Este diretório contém as duas redes neurais TensorFlow Lite (`float16`, `noCompress += "tflite"`) treinadas e embutidas diretamente no APK do **SomaTrem**:

1. `domino_detector.tflite` — Detector FPN anchor-free (`[1, 224, 224, 3]` → `[1, 28, 28, 5]`) que localiza faces de dominó em qualquer escala e orientação, rejeitando objetos externos.
2. `domino_half_classifier.tflite` — Classificador espacial em `stride 8` (`[1, 96, 96, 3]` → `[1, 17]`) para contagem exata de `0` a `15` pontos por face (pips coloridos de Mexican Train, amarelos claros, pretos e com reflexo) + classe `16` de rejeição de fundo, combinado com validação geométrica OpenCV 4.10.0.
