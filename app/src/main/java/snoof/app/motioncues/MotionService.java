package snoof.app.motioncues;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.IBinder;
import android.view.View;
import android.view.WindowManager;

public class MotionService extends Service implements SensorEventListener {
    private WindowManager windowManager;
    private MotionView motionView;
    private SensorManager sensorManager;
    private Sensor linearAccel;

    // Physics constants for high-energy motion
    private float smoothX = 0, smoothY = 0;
    private final float FILTER_FACTOR = 0.05f;
    private final float SENSITIVITY = 120.0f;
    private final float FRICTION = 0.65f;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startForeground(1, getNotification());

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        linearAccel = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);

        motionView = new MotionView(this);

        // Window Flags for true edge-to-edge drawing under status bars
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE |
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);

        // Ensures the overlay fills the area around the camera cutout/notch
        params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;

        windowManager.addView(motionView, params);

        if (linearAccel != null) {
            sensorManager.registerListener(this, linearAccel, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        // Smooth out raw sensor jitter
        smoothX = (event.values[0] * FILTER_FACTOR) + (smoothX * (1 - FILTER_FACTOR));
        smoothY = (event.values[1] * FILTER_FACTOR) + (smoothY * (1 - FILTER_FACTOR));

        // Update the view physics
        motionView.updatePhysics(-smoothX * SENSITIVITY, smoothY * SENSITIVITY);
    }

    private class MotionView extends View {
        private final Paint paint;
        private float offsetX = 0, offsetY = 0;
        private final int GRID_SPACING = 300; // Density of the diagonal grid

        public MotionView(Context context) {
            super(context);
            paint = new Paint();
            paint.setColor(getContext().getColor(android.R.color.system_accent1_100));
            paint.setAntiAlias(true);
        }

        public void updatePhysics(float x, float y) {
            // Apply cumulative offset with friction to settle dots back to center
            this.offsetX = (this.offsetX + x) * FRICTION;
            this.offsetY = (this.offsetY + y) * FRICTION;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            float centerX = w / 2f;
            float centerY = h / 2f;

            int rowCount = 0;
            // Draw a wider area than the screen to allow for dot movement
            for (float y = -GRID_SPACING * 2; y < h + GRID_SPACING * 2; y += GRID_SPACING) {
                rowCount++;
                // Shift every second row by half a space for the diagonal pattern
                float rowShift = (rowCount % 2 == 0) ? GRID_SPACING / 2f : 0;

                for (float x = -GRID_SPACING * 2; x < w + GRID_SPACING * 2; x += GRID_SPACING) {

                    // The Modulo makes the grid loop infinitely
                    float drawX = x + rowShift + (offsetX % GRID_SPACING);
                    float drawY = y + (offsetY % GRID_SPACING);

                    // Calculate distance from center to manage "The Hole" and scaling
                    double dist = Math.sqrt(Math.pow(drawX - centerX, 2) + Math.pow(drawY - centerY, 2));
                    float maxDist = Math.min(w, h) * 0.9f;
                    float factor = (float) (dist / maxDist);

                    // Skip drawing if inside the small central "clean" area
                    if (factor < 0.25f) continue;

                    if (factor > 1.0f) factor = 1.0f;

                    // Calculate dot size: sqrt(factor) makes them get big fast once they appear
                    float radius = (float) (Math.sqrt(factor) * 24);

                    // Opacity increases as dots move away from center
                    int alpha = (int) (Math.pow(factor, 2) * 255);

                    paint.setAlpha(alpha);
                    canvas.drawCircle(drawX, drawY, radius, paint);
                }
            }
        }
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel("motion_cues",
                "Motion Service Active", NotificationManager.IMPORTANCE_MIN);
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }

    private Notification getNotification() {
        return new Notification.Builder(this, "motion_cues")
                .setContentTitle("Vehicle Motion Cues")
                .setContentText("Anti-Motion Sickness active")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (motionView != null) {
            windowManager.removeView(motionView);
        }
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}