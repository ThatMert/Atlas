# Assets Klasörü

Bu klasör aşağıdaki model dosyalarını içermelidir:

## Porcupine Wake Word Model
- **Konum**: `porcupine/jarvis_android.ppn`
- **Açıklama**: Picovoice Porcupine custom wake word modeli
- **Nasıl alınır**: Picovoice Console'dan custom wake word oluşturup Android için .ppn dosyasını indirin

## Vosk Speech Recognition Model
- **Konum**: `vosk/model/`
- **Açıklama**: Vosk offline konuşma tanıma modeli (Türkçe)
- **Nasıl alınır**: https://alphacephei.com/vosk/models adresinden Türkçe model indirin ve model klasörünü buraya kopyalayın

## MiniLM ONNX Model
- **Konum**: `minilm/minilm-l6-v2.onnx`
- **Açıklama**: MiniLM-L6-v2 ONNX modeli (text embedding için)
- **Nasıl alınır**: HuggingFace'ten ONNX formatında export edilmiş model

## Intent Embeddings
- **Konum**: `intents.json`
- **Açıklama**: Intent'lerin embedding vektörleri
- **Not**: Bu dosya MiniLM modeli kullanılarak örnek cümlelerden üretilmelidir

