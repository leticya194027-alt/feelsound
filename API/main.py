import pyaudio
import librosa
import numpy as np
import wave
import keras
import yamnet.params as params
import yamnet.yamnet as yamnet_model
import os

# Carregar modelo
yamnet = yamnet_model.yamnet_frames_model(params)
yamnet.load_weights('yamnet/yamnet.h5')
yamnet_classes = yamnet_model.class_names('yamnet/yamnet_class_map.csv')

# Pastas
SAVE_DIR = "captured_audio"
os.makedirs(SAVE_DIR, exist_ok=True)

# Duração da captura
SECONDS = 5
frame_len = int(params.SAMPLE_RATE * SECONDS)

# Microfone
p = pyaudio.PyAudio()
stream = p.open(
    format=pyaudio.paInt16,
    channels=1,
    rate=params.SAMPLE_RATE,
    input=True,
    frames_per_buffer=frame_len
)

print("🔊 Monitoramento iniciado... (5s por análise)")

file_counter = 1

while True:
    # Capturar 5s de áudio bruto
    data = stream.read(frame_len, exception_on_overflow=False)

    # Salvar como WAV
    filename = f"audio_{file_counter:04d}.wav"
    filepath = os.path.join(SAVE_DIR, filename)

    wf = wave.open(filepath, 'wb')
    wf.setnchannels(1)
    wf.setsampwidth(p.get_sample_size(pyaudio.paInt16))
    wf.setframerate(params.SAMPLE_RATE)
    wf.writeframes(data)
    wf.close()

    print(f"\n💾 Áudio salvo: {filepath}")

    file_counter += 1

    # Converter para float para o modelo
    frame_data = librosa.util.buf_to_float(data, n_bytes=2, dtype=np.int16)

    # Predição
    scores, _ = yamnet.predict(np.reshape(frame_data, [1, -1]))
    prediction = np.mean(scores, axis=0)

    # Top 5 classes
    top5 = np.argsort(prediction)[::-1][:5]

    print("🎧 Resultado (últimos 5s):")
    for i in top5:
        print(f"  {yamnet_classes[i]:12s}: {prediction[i]:.3f}")