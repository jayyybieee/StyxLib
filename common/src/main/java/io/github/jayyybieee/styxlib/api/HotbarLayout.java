package io.github.jayyybieee.styxlib.api;

/** A compact centered station inventory strip, independent of the items it displays. */
public record HotbarLayout(int width, int height, int count, int slotSize, int bottomMargin) {
    public int x() { return (width - slotSize * count) / 2; }
    public int y() { return height - slotSize - bottomMargin; }
    public int x(int slot) { return x() + slot * slotSize; }

    public int slotAt(double mouseX, double mouseY) {
        if (mouseY < y() || mouseY >= y() + slotSize || mouseX < x() || mouseX >= x() + count * slotSize) return -1;
        return (int)((mouseX - x()) / slotSize);
    }
}
