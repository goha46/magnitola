package com.example.myapplication;

public class Song {
    private long id;
    private String title;
    private String artist;
    private String path;
    private long duration;
    private boolean isAggressive;
    private float confidence;

    public Song(long id, String title, String artist, String path, long duration) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.path = path;
        this.duration = duration;
        this.isAggressive = false;
        this.confidence = 0;
    }

    // Геттеры и сеттеры (Alt+Insert → Getter and Setter)
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getArtist() { return artist; }
    public void setArtist(String artist) { this.artist = artist; }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public long getDuration() { return duration; }
    public void setDuration(long duration) { this.duration = duration; }

    public boolean isAggressive() { return isAggressive; }
    public void setAggressive(boolean aggressive) { isAggressive = aggressive; }

    public float getConfidence() { return confidence; }
    public void setConfidence(float confidence) { this.confidence = confidence; }

    public String getFormattedDuration() {
        long minutes = (duration / 1000) / 60;
        long seconds = (duration / 1000) % 60;
        return String.format("%d:%02d", minutes, seconds);
    }
}