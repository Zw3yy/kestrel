package kestrelmod.client;

/**
 * Last visibility answer, stored on each entity and block entity. The render thread starts a check,
 * the culling thread finishes it.
 */
public interface CullState {
	boolean kestrel$isHidden();

	long kestrel$checkedAtMs();

	/** Identifies the camera and target positions the last answer was for. */
	long kestrel$positionKey();

	/** Returns false if a check is already running. */
	boolean kestrel$beginCheck();

	void kestrel$finishCheck(boolean hidden, long checkedAtMs, long positionKey);
}
