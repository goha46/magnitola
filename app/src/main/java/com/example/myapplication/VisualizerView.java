package com.example.myapplication;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

public class VisualizerView extends View {
    private Paint paint;
    private Path path;
    private float[] points;
    private float amplitude = 0;

    public VisualizerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint = new Paint();
        paint.setColor(Color.parseColor("#6200EE"));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5);
        paint.setAntiAlias(true);

        path = new Path();
    }

    public void updateAmplitude(float amp) {
        this.amplitude = amp;
        invalidate(); // перерисовать
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();

        if (width == 0 || height == 0) return;

        path.reset();

        float centerY = height / 2;
        float maxAmplitude = height * 0.4f;

        for (int x = 0; x < width; x += 10) {
            float y = centerY + (float)Math.sin(x * 0.05 + System.currentTimeMillis() * 0.01) * amplitude * maxAmplitude;

            if (x == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }

        canvas.drawPath(path, paint);
    }
}