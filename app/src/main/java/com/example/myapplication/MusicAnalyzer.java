package com.example.myapplication;

import android.media.MediaPlayer;
import android.media.audiofx.Visualizer;
import java.io.IOException;

public class MusicAnalyzer {

    public static class AnalysisResult {
        public float tempo;        // темп (BPM)
        public float energy;        // энергия (0-1)
        public float duration;      // длительность в секундах
        public float brightness;    // яркость/высота звука
        public boolean isAggressive; // агрессивная ли музыка

        public AnalysisResult(float tempo, float energy, float brightness, float duration) {
            this.tempo = tempo;
            this.energy = energy;
            this.brightness = brightness;
            this.duration = duration;

            // Улучшенная эвристика для определения агрессивности
            float aggressiveScore = (tempo / 200) * 0.4f + energy * 0.4f + brightness * 0.2f;
            this.isAggressive = aggressiveScore > 0.5f;
        }

        public String getCategory() {
            return isAggressive ? "АГРЕССИВНАЯ 🔴" : "СПОКОЙНАЯ 🟢";
        }

        public float getConfidence() {
            float confidence = (Math.abs(tempo - 120) / 120) * 30 + energy * 40 + brightness * 30;
            return Math.min(99, confidence);
        }
    }

    public static AnalysisResult analyze(String filePath) {
        MediaPlayer mediaPlayer = null;
        Visualizer visualizer = null;

        try {
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(filePath);
            mediaPlayer.prepare();

            float duration = mediaPlayer.getDuration() / 1000f;

            // Создаем визуализатор для получения данных о звуке
            visualizer = new Visualizer(mediaPlayer.getAudioSessionId());
            visualizer.setCaptureSize(Visualizer.getCaptureSizeRange()[1]);

            final float[] energyValue = {0};
            final float[] brightnessValue = {0};

            visualizer.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                @Override
                public void onWaveFormDataCapture(Visualizer visualizer, byte[] waveform, int samplingRate) {
                    // Анализ энергии (громкости)
                    float sum = 0;
                    for (byte b : waveform) {
                        sum += Math.abs(b);
                    }
                    energyValue[0] = sum / (waveform.length * 128.0f);
                }

                @Override
                public void onFftDataCapture(Visualizer visualizer, byte[] fft, int samplingRate) {
                    // Анализ яркости (частотный спектр)
                    if (fft.length > 4) {
                        float highFreq = 0, lowFreq = 0;
                        for (int i = 2; i < fft.length / 4; i++) {
                            lowFreq += Math.abs(fft[i]);
                        }
                        for (int i = fft.length / 4; i < fft.length / 2; i++) {
                            highFreq += Math.abs(fft[i]);
                        }
                        brightnessValue[0] = highFreq / (lowFreq + highFreq + 1);
                    }
                }
            }, Visualizer.getMaxCaptureRate() / 2, true, true);

            mediaPlayer.start();
            visualizer.setEnabled(true);

            // Анализируем первые 10 секунд
            Thread.sleep(Math.min(10000, (long)(duration * 1000)));

            mediaPlayer.stop();
            visualizer.setEnabled(false);

            // Определяем темп (BPM) - упрощенно
            float tempo = 80 + energyValue[0] * 100 + brightnessValue[0] * 40;

            return new AnalysisResult(tempo, energyValue[0], brightnessValue[0], duration);

        } catch (IOException | InterruptedException | RuntimeException e) {
            e.printStackTrace();
            return new AnalysisResult(100, 0.3f, 0.5f, 0);
        } finally {
            if (mediaPlayer != null) {
                mediaPlayer.release();
            }
            if (visualizer != null) {
                visualizer.release();
            }
        }
    }
}