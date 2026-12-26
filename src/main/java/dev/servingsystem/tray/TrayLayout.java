package dev.servingsystem.tray;

// Coordinates in model pixels. Zero means vacant, 1..5 encode 0..4 servings.
public enum TrayLayout {
	SMALL(1, 1), MEDIUM(2, 2), LARGE(3, 2);

	public static final float DISH_WIDTH = 4.25F;
	public final int columns, rows, capacity;

	TrayLayout(int columns, int rows) {
		this.columns = columns;
		this.rows = rows;
		capacity = columns * rows;
	}

	public float x(int slot) {
		return 8 + 5 * (slot % columns - (columns - 1) / 2F);
	}

	public float z(int slot) {
		return 8 + 5 * (slot / columns - (rows - 1) / 2F);
	}

	// Clockwise quarter turns about the block center, viewed from above.
	public static double rotateX(double x, double z, int turns) {
		return switch (turns & 3) {
			case 0 -> x;
			case 1 -> 16 - z;
			case 2 -> 16 - x;
			default -> z;
		};
	}

	public static double rotateZ(double x, double z, int turns) {
		return rotateX(z, 16 - x, turns);
	}

	public int hit(double x, double z, int turns) {
		return hit(rotateX(x, z, -turns), rotateZ(x, z, -turns));
	}

	public int hit(double x, double z) {
		int col = (int) Math.floor((x - 8) / 5 + columns / 2.0);
		int row = (int) Math.floor((z - 8) / 5 + rows / 2.0);
		return col < 0 || row < 0 || col >= columns || row >= rows ? -1 : row * columns + col;
	}

	public int firstEmpty(long data) {
		for (int i = 0; i < capacity; i++) {
			if (get(data, i) == -1) return i;
		}
		return -1;
	}

	public int get(long data, int slot) {
		int code = (int) (data >>> (3 * slot) & 7);
		return code <= 5 ? code - 1 : -1;
	}

	public long put(long data, int slot, int servings) {
		if (slot < 0 || slot >= capacity || servings < -1 || servings > 4) {
			throw new IllegalArgumentException("Invalid tray slot or portion");
		}
		return put(data, slot, servings, 0);
	}

	// Legacy servings occupy bits 0..17. Zero in the new type field means rice.
	public int kind(long data, int slot) {
		// Retain the original 30 bits and append four high bits per slot.
		int low = (int) (data >>> (18 + slot * 2)) & 3;
		int high = (int) (data >>> (30 + slot * 4)) & 15;
		return low | (high << 2);
	}

	public long put(long data, int slot, int servings, int kind) {
		if (slot < 0 || slot >= capacity || servings < -1 || servings > 4 || kind < 0 || kind > 63)
			throw new IllegalArgumentException("Invalid dish");
		int typeShift = 18 + slot * 2;
		if (servings < 0) kind = 0;
		int highShift = 30 + slot * 4;
		data = (data & ~(15L << highShift)) | ((long) (kind >>> 2) << highShift);
		data = (data & ~(3L << typeShift)) | ((kind & 3L) << typeShift);
		int shift = slot * 3;
		return (data & ~(7 << shift)) | ((servings + 1) << shift);
	}
}
