package snoof.app.motioncues;

import android.app.StatusBarManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private boolean isRunning = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button btnOverlay = findViewById(R.id.btnOverlay);
        Button btnBattery = findViewById(R.id.btnBattery);
        Button btnTile = findViewById(R.id.btnTile);
        Button btnToggle = findViewById(R.id.btnToggle);

        btnOverlay.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        });

        btnBattery.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
            startActivity(intent);
        });

        btnTile.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                StatusBarManager statusBarManager = (StatusBarManager) getSystemService(Context.STATUS_BAR_SERVICE);
                ComponentName componentName = new ComponentName(this, MotionTileService.class);

                // Pointing to the new larger drawable specifically for the tile
                Icon icon = Icon.createWithResource(this, R.drawable.ic_tile_motion);

                statusBarManager.requestAddTileService(
                        componentName,
                        "Motion Cues",
                        icon,
                        getMainExecutor(),
                        result -> {
                            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                                Toast.makeText(this, "Tile added to Quick Settings!", Toast.LENGTH_SHORT).show();
                            }
                        }
                );
            } else {
                Toast.makeText(this, "Manual addition required on this Android version.", Toast.LENGTH_LONG).show();
            }
        });

        btnToggle.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Please grant Overlay permission first!", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(this, MotionService.class);
            if (!isRunning) {
                startForegroundService(intent);
                btnToggle.setText("STOP");
                btnToggle.setBackgroundColor(0xFFFF5252); // Material Red
                isRunning = true;
            } else {
                stopService(intent);
                btnToggle.setText("START");
                btnToggle.setBackgroundColor(0xFF00E676); // Material Green
                isRunning = false;
            }
        });
    }
}