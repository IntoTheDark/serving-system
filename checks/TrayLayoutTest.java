package dev.servingsystem.tray;

// Standalone so the layout and serialization checks also run without Minecraft.
public final class TrayLayoutTest {
	public static void main(String[] args) {
		var large = TrayLayout.LARGE;
		long mixed = 0;
		for (int i = 0; i < 6; i++) mixed = large.put(mixed, i, i % 5, i * 7);
		for (int i = 0; i < 6; i++) {
			check(large.kind(mixed, i) == i * 7 && large.get(mixed, i) == i % 5);
			long cleared = large.put(mixed, i, -1);
			check(large.put(cleared, i, i % 5, i * 7) == mixed);
		}
		check(large.kind(3 << 28, 5) == 3);
		int tested = 0;
		for (TrayLayout layout : TrayLayout.values()) {
			for (int slot = 0; slot < layout.capacity; slot++) {
				for (int kind = 0; kind < 64; kind++) {
					for (int portions = 0; portions <= 4; portions++) {
						long data = layout.put(0, slot, portions, kind);
						check(layout.get(data, slot) == portions && layout.kind(data, slot) == kind);
						check(layout.put(data, slot, -1) == 0);
					}
				}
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
				float radius = TrayLayout.DISH_WIDTH / 2;
				check(radius == 2.125F && x >= radius && x <= 16 - radius && z >= radius && z <= 16 - radius);
				check(layout.hit(x - radius, z + radius) == slot);
				check(layout.hit(x + radius, z - radius) == slot);
			}
			check(layout.hit(0, 0) == -1 && layout.hit(16, 16) == -1);
			for (int n = 0; n < Math.pow(6, layout.capacity); n++) {
				long data = 0; int digits = n, empty = -1;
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
					long taken = layout.put(data, slot, -1);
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
