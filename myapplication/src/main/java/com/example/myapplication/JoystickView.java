package com.example.myapplication;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

public class JoystickView extends View {

    float centerX, centerY;

    // joystick boyutları
    float baseRadius = 300;
    float hatRadius = 120;

    float joyX = 0;
    float joyY = 0;

    Paint basePaint = new Paint();
    Paint hatPaint = new Paint();
    Paint borderPaint = new Paint();
    Paint shadowPaint = new Paint();
    Paint highlightPaint = new Paint();

    public interface JoystickListener {
        void onMove(float angle, float power);
    }

    JoystickListener listener;

    public void setListener(JoystickListener l) {
        listener = l;
    }

    public JoystickView(Context context) {
        super(context);

        // taban
        basePaint.setARGB(255, 60, 60, 60);
        basePaint.setStyle(Paint.Style.FILL);

        // joystick topu
        hatPaint.setARGB(255, 255, 80, 80);
        hatPaint.setStyle(Paint.Style.FILL);

        // kenar
        borderPaint.setARGB(255, 30, 30, 30);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(12);

        // gölge
        shadowPaint.setARGB(80, 0, 0, 0);

        // parlama
        highlightPaint.setARGB(120, 255, 255, 255);
    }

    @Override
    protected void onDraw(Canvas canvas) {

        centerX = getWidth() / 2;
        centerY = getHeight() / 2;

        // taban gölgesi
        canvas.drawCircle(centerX + 12, centerY + 12, baseRadius, shadowPaint);

        // joystick tabanı
        canvas.drawCircle(centerX, centerY, baseRadius, basePaint);

        // kenar
        canvas.drawCircle(centerX, centerY, baseRadius, borderPaint);

        // joystick topu gölge
        canvas.drawCircle(centerX + joyX + 8, centerY + joyY + 8, hatRadius, shadowPaint);

        // joystick topu
        canvas.drawCircle(centerX + joyX, centerY + joyY, hatRadius, hatPaint);

        // parlama efekti
        canvas.drawCircle(centerX + joyX - 40, centerY + joyY - 40, hatRadius / 3, highlightPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {

        float dx = event.getX() - centerX;
        float dy = event.getY() - centerY;

        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        if (distance > baseRadius) {
            dx = dx * baseRadius / distance;
            dy = dy * baseRadius / distance;
        }

        joyX = dx;
        joyY = dy;

        invalidate();

        float angle = (float) Math.toDegrees(Math.atan2(-dy, dx));
        float power = distance / baseRadius;

        if (listener != null)
            listener.onMove(angle, power);

        if (event.getAction() == MotionEvent.ACTION_UP) {

            joyX = 0;
            joyY = 0;

            invalidate();

            if (listener != null)
                listener.onMove(0, 0);
        }

        return true;
    }
}