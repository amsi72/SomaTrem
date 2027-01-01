# Pasta de Modelo TFLite Embutido

Para embutir um modelo neural treinado diretamente no APK (sem download), coloque o arquivo aqui com o nome:

`domino_detector.tflite`

O runtime `org.tensorflow:tensorflow-lite:2.16.1` já está integrado no aplicativo e configurado com `noCompress += "tflite"`. O `TfLiteDominoScanner` carrega `assets/models/domino_detector.tflite` automaticamente em tempo de execução.
