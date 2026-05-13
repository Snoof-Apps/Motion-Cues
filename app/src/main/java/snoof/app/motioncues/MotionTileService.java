package snoof.app.motioncues;

import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class MotionTileService extends TileService {
    @Override
    public void onClick() {
        Tile tile = getQsTile();
        boolean isActive = (tile.getState() == Tile.STATE_ACTIVE);

        Intent intent = new Intent(this, MotionService.class);
        if (!isActive) {
            startForegroundService(intent);
            tile.setState(Tile.STATE_ACTIVE);
        } else {
            stopService(intent);
            tile.setState(Tile.STATE_INACTIVE);
        }
        tile.updateTile();
    }
}