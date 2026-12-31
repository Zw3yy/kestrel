package kestrelmod.client.hud;

import java.util.Arrays;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/** The rectangles on one GUI layer, packed for fast overlap checks. */
public final class BoundsList {
	private int[] edges = new int[16];
	private int length;
	private int left = Integer.MAX_VALUE;
	private int top = Integer.MAX_VALUE;
	private int right = Integer.MIN_VALUE;
	private int bottom = Integer.MIN_VALUE;

	public void add(ScreenRectangle bounds) {
		if (bounds == null) return;
		if (length == edges.length) edges = Arrays.copyOf(edges, length * 2);
		int l = bounds.left(), t = bounds.top(), r = bounds.right(), b = bounds.bottom();
		edges[length++] = l;
		edges[length++] = t;
		edges[length++] = r;
		edges[length++] = b;
		left = Math.min(left, l);
		top = Math.min(top, t);
		right = Math.max(right, r);
		bottom = Math.max(bottom, b);
	}

	/** Same rule as ScreenRectangle.intersects: touching edges do not count. */
	public boolean intersects(ScreenRectangle bounds) {
		int l = bounds.left(), t = bounds.top(), r = bounds.right(), b = bounds.bottom();
		if (left >= r || right <= l || top >= b || bottom <= t) return false;
		int[] edges = this.edges;
		// Newest first, since new elements usually sit on top of recent ones.
		for (int i = length - 4; i >= 0; i -= 4) {
			if (edges[i] < r && edges[i + 2] > l && edges[i + 1] < b && edges[i + 3] > t) return true;
		}
		return false;
	}
}
