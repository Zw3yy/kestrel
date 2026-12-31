package kestrelmod.collision;

public interface LargeShapes {
	/** False only if no block in here reaches outside of its own cube, like fences do. */
	boolean kestrel$mayHaveLargeShapes();
}
