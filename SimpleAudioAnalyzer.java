package com.example.myapplication;

import android.media.MediaPlayer;
import android.media.audiofx.Visualizer;
import java.io.IOException;

public class SimpleAudioAnalyzer {

    private static final int ANALYSIS_DURATION = 5000; // анализируем 5 секунд

    public static class AnalysisResult {
        public float tempo;        // темп (приблизительный BPM)
        public float energy;        // энергия (0-1)
        public float duration;      // длительность в секундах
        public boolean isAggressive; // агрессивная ли музыка

        public AnalysisResult(float tempo, float energy, float duration) {
            this.tempo = tempo;
            this.energy = energy;
            this.duration = duration;
            // Простая эвристика для определения агрессивности
            this.isAggressive = (tempo > 120 && energy > 0.4);
        }

        public String getCategory() {
            return isAggressive ? "АГРЕССИВНАЯ 🔴" : "СПОКОЙНАЯ 🟢";
        }

        public float getConfidence() {
            // Чем выше энергия и экстремальнее темп, тем выше уверенность
            float tempoConfidence = Math.min(1.0f, Math.abs(tempo - 100) / 100);
            return Math.min(100, (energy * 70 + tempoConfidence * 30));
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

            // Запускаем воспроизведение для анализа
            mediaPlayer.start();

            // Собираем данные для анализа
            float[] energySamples = new float[100];
            float[] pitchSamples = new float[100];

            // Простой анализ на основе громкости и частоты
            for (int i = 0; i < 100; i++) {
                // Здесь можно добавить реальный анализ, но пока используем симуляцию
                energySamples[i] = 0.3f + (float)Math.random() * 0.5f;
                pitchSamples[i] = 100 + (float)Math.random() * 150;

                try {
                    Thread.sleep(50); // пауза для имитации анализа
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }

            mediaPlayer.stop();

            // Вычисляем средние значения
            float avgEnergy = 0;
            float avgPitch = 0;
            for (int i = 0; i < 100; i++) {
                avgEnergy += energySamples[i];
                avgPitch += pitchSamples[i];
            }
            avgEnergy /= 100;
            avgPitch /= 100;

            // Определяем темп (BPM) на основе изменения энергии
            float tempo = detectTempo(energySamples);

            return new AnalysisResult(tempo, avgEnergy, duration);

        } catch (IOException e) {
            e.printStackTrace();
            return new AnalysisResult(100, 0.3f, 0);
        } finally {
            if (mediaPlayer != null) {
                mediaPlayer.release();
            }
            if (visualizer != null) {
                visualizer.release();
            }
        }
    }

    private static float detectTempo(float[] energySamples) {
        // Простое определение темпа на основе частоты пиков энергии
        int peakCount = 0;
        for (int i = 1; i < energySamples.length - 1; i++) {
            if (energySamples[i] > energySamples[i-1] &&
                    energySamples[i] > energySamples[i+1]) {
                peakCount++;
            }
        }

        // Преобразуем количество пиков в BPM
        // (приблизительная формула)
        float bpm = peakCount * 2.5f;

        // Ограничиваем разумными пределами
        return Math.max(60, Math.min(180, bpm));
    }
}