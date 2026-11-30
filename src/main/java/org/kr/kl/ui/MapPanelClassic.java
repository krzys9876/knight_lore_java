package org.kr.kl.ui;

import org.kr.kl.objects.Font;
import org.kr.kl.objects.Location;
import org.kr.kl.objects.Locations;
import org.kr.kl.objects.SpriteData;

import java.util.Arrays;

public class MapPanelClassic extends GamePanel {
    private static final int ROW_COL = 0x10;
    private VideoMemoryLinear memory;
    private Font font;

    private final GamePanel previewPanel;
    private Locations locations;
    private int selectedId = -1;
    private int currentId = -1;

    private final int[] unmarked = new int[] {0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF};
    private final int[] marked = new int[] {0x00, 0x7E, 0x7E, 0x7E, 0x7E, 0x7E, 0x7E, 0x00};

    private final int offsetX = 3; // from left
    private final int offsetY = 18; // from top

    public MapPanelClassic(GamePanel previewPanel) {
        super();
        this.previewPanel = previewPanel;
    }


    public void setLocations(Locations locations) { this.locations = locations; }
    public void setFont(Font font) { this.font = font; }
    public void initVideoMemory(SpriteData spriteData) {
        memory = new VideoMemoryLinear(spriteData);
    }

    public void drawMap(Locations locations, int currentLocId) {
        clear();
        currentId = currentLocId;
        if(locations == null) return; // this should be initialized by now

        for(Location loc : locations.locations) drawOne(loc.id, loc.getAttr(), Color.BLACK, false);
        if(selectedId == -1) updatePreview(currentLocId);
        printLegend();
        markSelected();
        markCurrent();
        repaint();
    }

    private void printLegend() {
        int legentAttr = Color.getAttribute(Color.WHITE, Color.BLACK, false, false);
        int legendMargin = 1;

        memory.printText("0123456789ABCDEF", offsetX, 23-offsetY+16+ legendMargin, font, legentAttr);
        memory.printText("0123456789ABCDEF", offsetX, 23-offsetY-1- legendMargin, font, legentAttr);
        for(int i=0; i<ROW_COL; i++) {
            memory.printText(String.format("%01X", i), offsetX - 1 - legendMargin, 23-(offsetY-i), font, legentAttr);
            memory.printText(String.format("%01X", i), offsetX - 1 + ROW_COL + 1 + legendMargin, 23-(offsetY-i), font, legentAttr);
        }

        memory.printText("CURRENT", 22, 20, font, legentAttr);
        String currRoomTxt = "ROOM: " + ((currentId!=-1) ? String.format("%02X", currentId) : "");
        memory.printText(currRoomTxt, 22, 18, font, legentAttr);

        memory.printText("SELECTED", 22, 15, font, legentAttr);
        String selectedRoomTxt = "ROOM: " + ((selectedId!=-1) ? String.format("%02X", selectedId) : "");
        memory.printText(selectedRoomTxt, 22, 13, font, legentAttr);

        memory.printText("VISITED", 22, 10, font, legentAttr);
        String locationsVisitedTxt = "ROOMS: " + ((locations!=null) ? String.format("%d", locations.countVisited()) : "");
        memory.printText(locationsVisitedTxt, 22, 8, font, legentAttr);
    }

    public void updatePreview(int locId) {
        selectedId = locId;
        if(locations == null || !locations.exists(locId)) return;
        Location loc = locations.get(locId);
        int attr = loc.getAttr();
        VideoMemory memory = loc.getPreview();
        for(int a = memory.attrStart; a < memory.endExcl; a ++) memory.setByteAt(a, attr);
        memory.printText(String.format("ROOM %02X", locId), 24, 0, font, Color.getAttribute(Color.WHITE, Color.BLACK, false, false));
        int[] pixels = memory.toPixels(false);

        previewPanel.setPixelData(pixels);
    }

    private void repaint() {
        setPixelData(memory.toPixels(false));
        repaintAction.run();
    }

    public void clear() {
        Arrays.fill(pixelData, 0);
        repaint();
    }

    private void drawOne(int id, int penColor, int bkColor, boolean mark) {
        int cellX = Location.xFromId(id);
        int cellY = Location.yFromId(id);
        boolean isVisited = locations.get(id).isVisited();

        int addr = cellX + offsetX + ((cellY + (23 - offsetY)) * 8) * 0x20;
        int attrAddr = memory.attrStart + (cellX + offsetX) + (offsetY - cellY) * 0x20;
        int attr = Color.getAttribute(penColor, bkColor, !isVisited, false);
        int[] pattern = mark ? marked : unmarked;
        for(int i = 0; i < 8; i++) memory.setByteAt(addr + i*0x20, pattern[i]);
        memory.setByteAt(attrAddr, attr);
        repaint();
    }

    private void markCurrent() {
        if(currentId == -1) return;
        mark(currentId, Color.WHITE);
    }

    private void markSelected() {
        if(selectedId == -1 || !locations.exists(selectedId)) return;
        mark(selectedId, Color.RED);
    }

    private void unmarkSelected() {
        if(selectedId == -1) return;
        unmark(selectedId);
    }

    private void unmark(int id) {
        drawOne(id, locations.get(id).getAttr(), Color.BLACK, false);
    }

    private void mark(int id, int bkColor) {
        drawOne(id, locations.get(id).getAttr(), bkColor, true);
    }

    public void doClick(int x, int y) {
        int row = (191-y)/8;
        int col = x/8;

        int cellX = col - offsetX;
        int cellY = row - (23 - offsetY);

        if(cellX<0 || cellX>0x0F || cellY<0 || cellY>0xF) return;

        updateAfterClick(Location.xyToId(cellX, cellY));
    }

    public void updateAfterClick(int locId) {
        if(locations.exists(locId)) {
            unmarkSelected();
            updatePreview(locId);
            printLegend();
            markSelected();
            markCurrent();
            repaint();
        }
    }
}
