package jbr.dt;
import android.service.quicksettings.*;
public class Tile extends TileService {
  static int state = android.service.quicksettings.Tile.STATE_INACTIVE;
  public void onTileAdded() { L.i("tile added"); }
  public void onStartListening() { L.i("tile listening"); android.service.quicksettings.Tile t = getQsTile(); t.setLabel(state == 2 ? "DT on" : "DT off"); t.setState(state); t.updateTile(); }
  public void onStopListening() { L.i("tile stopped"); }
  public void onClick() { state = state == 2 ? 1 : 2; L.i("tile click state=" + state); onStartListening(); }
}
