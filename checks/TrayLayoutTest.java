package dev.servingsystem.tray;

// Standalone so the layout and serialization checks also run without Minecraft.
public final class TrayLayoutTest {
	public static void main(String[] args) {
		int tested = 0;
		for (TrayLayout layout : TrayLayout.values()) {
			for (int slot = 0; slot < layout.capacity; slot++) {
				float x = layout.x(slot), z = layout.z(slot);
				double worldX = x, worldZ = z;
				for (int turn = 0; turn < 4; turn++) {
					check(TrayLayout.rotateX(x, z, turn) == worldX);
					check(TrayLayout.rotateZ(x, z, turn) == worldZ);
					check(layout.hit(worldX, worldZ, turn) == slot);
					check(layout.hit(worldX + 2, worldZ - 2, turn) == slot);
					double nextX = 16 - worldZ;
					worldZ = worldX;
					worldX = nextX;
				}
				float radius = 7 * TrayLayout.SCALE;
				check(radius == 2.125F && x >= radius && x <= 16 - radius && z >= radius && z <= 16 - radius);
				check(layout.hit(x - radius, z + radius) == slot);
				check(layout.hit(x + radius, z - radius) == slot);
			}
			check(layout.hit(0, 0) == -1 && layout.hit(16, 16) == -1);
			for (int n = 0; n < Math.pow(6, layout.capacity); n++) {
				int data = 0, digits = n, empty = -1;
				for (int slot = 0; slot < layout.capacity; slot++, digits /= 6) {
					int count = digits % 6 - 1;
					if (count == -1 && empty == -1) empty = slot;
					data = layout.put(data, slot, count);
				}
				check(layout.firstEmpty(data) == empty);
				digits = n;
				for (int slot = 0; slot < layout.capacity; slot++, digits /= 6) {
					int count = digits % 6 - 1;
					check(layout.get(data, slot) == count);
					int taken = layout.put(data, slot, -1);
					check(layout.get(taken, slot) == -1);
					check(layout.put(taken, slot, count) == data);
				}
				tested++;
			}
		}
		System.out.println("Passed " + tested + " tray configurations");
	}

	private static void check(boolean condition) {
		if (!condition) throw new AssertionError();
	}
}
