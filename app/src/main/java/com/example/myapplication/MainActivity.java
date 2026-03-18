package com.example.myapplication;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.appbar.MaterialToolbar;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private SongAdapter adapter;
    private List<Song> songList = new ArrayList<>();
    private ProgressBar progressBar;
    private MaterialButton btnLoadMusic;
    private TextView tvCurrentSong;
    private MaterialToolbar toolbar;

    // Элементы плеера
    private MediaPlayer mediaPlayer;
    private ImageButton btnPlayPause, btnPrev, btnNext, btnStop;
    private SeekBar seekBar;
    private TextView tvCurrentTime, tvTotalTime;
    private Handler seekHandler = new Handler();
    private Song currentPlayingSong;

    // Элементы статистики
    private ProgressBar calmProgress, aggressiveProgress;
    private TextView calmPercent, aggressivePercent, totalSongs, avgEnergy, moodRecommendation;
    private int aggressiveCount = 0;
    private int calmCount = 0;
    private float totalEnergySum = 0;

    private static final int REQUEST_PERMISSION = 100;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupRecyclerView();
        setupButtons();
        setupPlayerControls();

        // Для теста добавим демо-данные
        addDemoSongs();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progressBar);
        btnLoadMusic = findViewById(R.id.btnLoadMusic);
        tvCurrentSong = findViewById(R.id.tvCurrentSong);
        toolbar = findViewById(R.id.toolbar);

        // Элементы плеера
        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnPrev = findViewById(R.id.btnPrev);
        btnNext = findViewById(R.id.btnNext);
        btnStop = findViewById(R.id.btnStop);
        seekBar = findViewById(R.id.seekBar);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvTotalTime = findViewById(R.id.tvTotalTime);

        // Элементы статистики
        calmProgress = findViewById(R.id.calmProgress);
        aggressiveProgress = findViewById(R.id.aggressiveProgress);
        calmPercent = findViewById(R.id.calmPercent);
        aggressivePercent = findViewById(R.id.aggressivePercent);
        totalSongs = findViewById(R.id.totalSongs);
        avgEnergy = findViewById(R.id.avgEnergy);
        moodRecommendation = findViewById(R.id.moodRecommendation);

        setSupportActionBar(toolbar);

        mediaPlayer = new MediaPlayer();
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new SongAdapter(songList, new SongAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Song song) {
                playSelectedSong(song);
            }

            @Override
            public void onItemLongClick(Song song) {
                analyzeSong(song);
            }
        });

        recyclerView.setAdapter(adapter);
    }

    private void playSelectedSong(Song song) {
        tvCurrentSong.setText(song.getTitle() + " - " + song.getArtist());
        currentPlayingSong = song;

        stopSong();
        playSong();

        Toast.makeText(MainActivity.this,
                "▶️ " + song.getTitle(), Toast.LENGTH_SHORT).show();
    }

    private void setupButtons() {
        btnLoadMusic.setOnClickListener(v -> {
            checkPermissions();
        });
    }

    private void setupPlayerControls() {
        btnPlayPause.setOnClickListener(v -> {
            if (currentPlayingSong != null) {
                if (mediaPlayer.isPlaying()) {
                    pauseSong();
                } else {
                    playSong();
                }
            } else {
                Toast.makeText(this, "Сначала выберите трек", Toast.LENGTH_SHORT).show();
            }
        });

        btnStop.setOnClickListener(v -> stopSong());

        btnPrev.setOnClickListener(v -> {
            int currentIndex = songList.indexOf(currentPlayingSong);
            if (currentIndex > 0) {
                playSelectedSong(songList.get(currentIndex - 1));
            } else {
                Toast.makeText(this, "Это первый трек", Toast.LENGTH_SHORT).show();
            }
        });

        btnNext.setOnClickListener(v -> {
            int currentIndex = songList.indexOf(currentPlayingSong);
            if (currentIndex < songList.size() - 1) {
                playSelectedSong(songList.get(currentIndex + 1));
            } else {
                Toast.makeText(this, "Это последний трек", Toast.LENGTH_SHORT).show();
            }
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && mediaPlayer != null) {
                    mediaPlayer.seekTo(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void playSong() {
        if (currentPlayingSong != null) {
            try {
                if (!mediaPlayer.isPlaying()) {
                    if (mediaPlayer.getCurrentPosition() > 0) {
                        mediaPlayer.start();
                    } else {
                        mediaPlayer.reset();
                        mediaPlayer.setDataSource(currentPlayingSong.getPath());
                        mediaPlayer.prepare();
                        mediaPlayer.start();

                        seekBar.setMax(mediaPlayer.getDuration());
                        tvTotalTime.setText(formatTime(mediaPlayer.getDuration()));
                    }

                    btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
                    updateProgressBar();
                }
            } catch (IOException e) {
                e.printStackTrace();
                Toast.makeText(this, "Ошибка воспроизведения", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void pauseSong() {
        if (mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
        }
    }

    private void stopSong() {
        if (mediaPlayer.isPlaying()) {
            mediaPlayer.stop();
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
            seekBar.setProgress(0);
            tvCurrentTime.setText("00:00");
        }
        try {
            mediaPlayer.prepareAsync();
        } catch (IllegalStateException e) {
            e.printStackTrace();
        }
    }

    private void updateProgressBar() {
        seekHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                    int currentPosition = mediaPlayer.getCurrentPosition();
                    seekBar.setProgress(currentPosition);
                    tvCurrentTime.setText(formatTime(currentPosition));
                    seekHandler.postDelayed(this, 1000);
                }
            }
        }, 1000);
    }

    private String formatTime(int milliseconds) {
        int seconds = (milliseconds / 1000) % 60;
        int minutes = (milliseconds / (1000 * 60)) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    private void checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {

                if (shouldShowRequestPermissionRationale(Manifest.permission.READ_MEDIA_AUDIO)) {
                    new AlertDialog.Builder(this)
                            .setTitle("Доступ к музыке")
                            .setMessage("Приложению нужен доступ к вашей музыке, чтобы анализировать треки и создавать плейлисты")
                            .setPositiveButton("Разрешить", (dialog, which) -> {
                                requestPermissions(new String[]{Manifest.permission.READ_MEDIA_AUDIO},
                                        REQUEST_PERMISSION);
                            })
                            .setNegativeButton("Отмена", null)
                            .show();
                } else {
                    requestPermissions(new String[]{Manifest.permission.READ_MEDIA_AUDIO},
                            REQUEST_PERMISSION);
                }
            } else {
                loadMusic();
            }
        } else {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {

                if (shouldShowRequestPermissionRationale(Manifest.permission.READ_EXTERNAL_STORAGE)) {
                    new AlertDialog.Builder(this)
                            .setTitle("Доступ к музыке")
                            .setMessage("Приложению нужен доступ к вашей музыке, чтобы анализировать треки")
                            .setPositiveButton("Разрешить", (dialog, which) -> {
                                requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                                        REQUEST_PERMISSION);
                            })
                            .setNegativeButton("Отмена", null)
                            .show();
                } else {
                    requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                            REQUEST_PERMISSION);
                }
            } else {
                loadMusic();
            }
        }
    }

    private void loadMusic() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Нет разрешения на чтение музыки",
                        Toast.LENGTH_SHORT).show();
                return;
            }
        } else {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Нет разрешения на чтение музыки",
                        Toast.LENGTH_SHORT).show();
                return;
            }
        }

        // Сбрасываем статистику
        aggressiveCount = 0;
        calmCount = 0;
        totalEnergySum = 0;

        progressBar.setVisibility(View.VISIBLE);
        songList.clear();

        executor.execute(() -> {
            Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
            String[] projection = new String[]{
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.DATA,
                    MediaStore.Audio.Media.DURATION
            };

            String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";

            try (Cursor cursor = getContentResolver().query(
                    collection, projection, selection, null, null)) {

                if (cursor != null) {
                    int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                    int titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                    int artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                    int pathColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA);
                    int durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);

                    while (cursor.moveToNext()) {
                        long id = cursor.getLong(idColumn);
                        String title = cursor.getString(titleColumn);
                        String artist = cursor.getString(artistColumn);
                        String path = cursor.getString(pathColumn);
                        long duration = cursor.getLong(durationColumn);

                        if (duration > 30000) {
                            songList.add(new Song(id, title, artist, path, duration));
                        }
                    }
                }
            }

            mainHandler.post(() -> {
                adapter.notifyDataSetChanged();
                progressBar.setVisibility(View.GONE);
                updateStatistics();
                tvCurrentSong.setText("Загружено " + songList.size() + " треков");
                Toast.makeText(this, "Загружено: " + songList.size() + " треков",
                        Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void addDemoSongs() {
        songList.add(new Song(1, "Bohemian Rhapsody", "Queen", "", 354000));
        songList.add(new Song(2, "Imagine", "John Lennon", "", 183000));
        songList.add(new Song(3, "Billie Jean", "Michael Jackson", "", 294000));
        songList.add(new Song(4, "Smells Like Teen Spirit", "Nirvana", "", 301000));
        songList.add(new Song(5, "Hotel California", "Eagles", "", 391000));

        adapter.notifyDataSetChanged();

        // Сбрасываем статистику
        aggressiveCount = 0;
        calmCount = 0;
        totalEnergySum = 0;
        updateStatistics();

        tvCurrentSong.setText("Загружено " + songList.size() + " демо-треков");
    }

    private void analyzeSong(Song song) {
        progressBar.setVisibility(View.VISIBLE);

        executor.execute(() -> {
            try {
                MusicAnalyzer.AnalysisResult result = MusicAnalyzer.analyze(song.getPath());

                song.setAggressive(result.isAggressive);
                song.setConfidence(result.getConfidence());

                // Обновляем статистику
                if (result.isAggressive) {
                    aggressiveCount++;
                } else {
                    calmCount++;
                }
                totalEnergySum += result.energy;

                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    adapter.notifyDataSetChanged();
                    updateStatistics();
                    showAnalysisDialog(song, result);
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Ошибка анализа: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void updateStatistics() {
        int analyzedCount = aggressiveCount + calmCount;

        if (analyzedCount > 0) {
            int calmPercentValue = (calmCount * 100) / analyzedCount;
            int aggressivePercentValue = (aggressiveCount * 100) / analyzedCount;

            calmProgress.setProgress(calmPercentValue);
            aggressiveProgress.setProgress(aggressivePercentValue);

            calmPercent.setText(calmPercentValue + "%");
            aggressivePercent.setText(aggressivePercentValue + "%");

            float avgEnergyValue = totalEnergySum / analyzedCount;
            avgEnergy.setText(String.format("Ср. энергия: %.0f%%", avgEnergyValue * 100));

            if (aggressiveCount > calmCount * 1.5) {
                moodRecommendation.setText("🎸 Преобладает агрессивная музыка - отличный выбор для тренировок!");
                moodRecommendation.setBackgroundColor(0xFFFFEBEE);
            } else if (calmCount > aggressiveCount * 1.5) {
                moodRecommendation.setText("😌 У вас спокойная библиотека - идеально для отдыха и работы");
                moodRecommendation.setBackgroundColor(0xFFE8F5E8);
            } else {
                moodRecommendation.setText("⚖️ Сбалансированная библиотека - есть музыка на любой случай");
                moodRecommendation.setBackgroundColor(0xFFF3F3F3);
            }
        } else {
            calmProgress.setProgress(0);
            aggressiveProgress.setProgress(0);
            calmPercent.setText("0%");
            aggressivePercent.setText("0%");
            avgEnergy.setText("Ср. энергия: 0%");
            moodRecommendation.setText("👆 Анализируйте треки долгим нажатием для статистики");
            moodRecommendation.setBackgroundColor(0xFFF0F0F0);
        }

        totalSongs.setText("Всего треков: " + songList.size() +
                " (проанализировано: " + analyzedCount + ")");
    }

    private void showAnalysisDialog(Song song, MusicAnalyzer.AnalysisResult result) {
        String message = String.format(
                "🎵 **%s**\n" +
                        "👤 %s\n" +
                        "⏱️ Длительность: %.1f сек\n\n" +
                        "**РЕЗУЛЬТАТЫ АНАЛИЗА:**\n" +
                        "🎯 Категория: **%s**\n" +
                        "📊 Уверенность: **%.1f%%**\n" +
                        "⚡ Энергия: **%.1f%%**\n" +
                        "🎸 Темп: **%.0f BPM**\n" +
                        "✨ Яркость: **%.1f%%**\n\n" +
                        "%s",
                song.getTitle(),
                song.getArtist(),
                result.duration,
                result.getCategory(),
                result.getConfidence(),
                result.energy * 100,
                result.tempo,
                result.brightness * 100,
                getRecommendation(result)
        );

        new AlertDialog.Builder(MainActivity.this)
                .setTitle("Результат анализа")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .setIcon(result.isAggressive ?
                        android.R.drawable.ic_dialog_alert :
                        android.R.drawable.ic_dialog_info)
                .show();
    }

    private String getRecommendation(MusicAnalyzer.AnalysisResult result) {
        if (result.isAggressive) {
            if (result.energy > 0.7) {
                return "⚠️ **Очень агрессивная музыка!**\nРекомендуется осторожность при вождении или работе, требующей концентрации.";
            } else {
                return "⚠️ **Агрессивная музыка**\nМожет повышать уровень стресса. Рекомендуется делать перерывы.";
            }
        } else {
            if (result.energy > 0.5) {
                return "✅ **Энергичная, но спокойная музыка**\nХорошо подходит для занятий спортом или работы.";
            } else {
                return "✅ **Расслабляющая музыка**\nИдеально для отдыха, медитации или фонового прослушивания.";
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadMusic();
                Toast.makeText(this, "Разрешение получено! Загружаю музыку...",
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this,
                        "Нет разрешения на чтение музыки. Используются демо-треки.",
                        Toast.LENGTH_LONG).show();

                addDemoSongs();
                tvCurrentSong.setText("Демо-режим (нет доступа к музыке)");
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        seekHandler.removeCallbacksAndMessages(null);
    }
}