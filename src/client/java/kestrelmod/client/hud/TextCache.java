package kestrelmod.client.hud;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/** Reuses laid out HUD text from earlier frames. Render thread only. */
public final class TextCache {
	private static final Generations<String, FormattedCharSequence> SEQUENCES = new Generations<>();
	private static final Generations<Key, Font.PreparedText> TEXTS = new Generations<>();
	private static final Generations<WidthKey, Integer> WIDTHS = new Generations<>();
	private static Language language;

	private TextCache() {
	}

	/** Returns the same object for the same string, so that its layout can be found again. */
	public static FormattedCharSequence sequence(Language current, FormattedText text, String string) {
		if (current != language) {
			clear();
			language = current;
		}
		FormattedCharSequence sequence = SEQUENCES.get(string);
		if (sequence == null) {
			sequence = current.getVisualOrder(text);
			SEQUENCES.put(string, sequence);
		}
		return sequence;
	}

	public static Font.PreparedText prepare(Key key, Supplier<Font.PreparedText> layout) {
		Font.PreparedText text = TEXTS.get(key);
		if (text == null) {
			text = layout.get();
			if (isStable(key.text)) TEXTS.put(key, text);
		}
		return text;
	}

	/** The text must be a string, or something that never changes. */
	public static int width(Font font, Object text, Supplier<Integer> measure) {
		WidthKey key = new WidthKey(font, text);
		Integer width = WIDTHS.get(key);
		if (width == null) {
			width = measure.get();
			WIDTHS.put(key, width);
		}
		return width;
	}

	/** Must be called when glyph textures are thrown away, since laid out text points to them. */
	public static void clear() {
		SEQUENCES.clear();
		TEXTS.clear();
		WIDTHS.clear();
	}

	/** Scrambled text differs every frame, and glyphs that are player heads or sprites can load later. */
	private static boolean isStable(FormattedCharSequence text) {
		return text.accept((position, style, codepoint) -> !style.isObfuscated() && style.getFont() instanceof FontDescription.Resource);
	}

	public record Key(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow, boolean includeEmpty, int background) {
		@Override
		public boolean equals(Object other) {
			return other instanceof Key key && text == key.text && x == key.x && y == key.y && color == key.color && font == key.font
					&& shadow == key.shadow && includeEmpty == key.includeEmpty && background == key.background;
		}

		@Override
		public int hashCode() {
			int hash = System.identityHashCode(text);
			hash = 31 * hash + Float.floatToIntBits(x);
			hash = 31 * hash + Float.floatToIntBits(y);
			return 31 * hash + color;
		}
	}

	/** Strings by content, anything else by identity. */
	private record WidthKey(Font font, Object text) {
		@Override
		public boolean equals(Object other) {
			return other instanceof WidthKey key && font == key.font
					&& (text == key.text || text instanceof String string && string.equals(key.text));
		}

		@Override
		public int hashCode() {
			return text instanceof String ? text.hashCode() : System.identityHashCode(text);
		}
	}

	/** A bounded map: when full, whatever was not used since the last time it filled up is dropped. */
	private static final class Generations<K, V> {
		private static final int LIMIT = 1024;
		private Map<K, V> current = new HashMap<>();
		private Map<K, V> previous = new HashMap<>();

		V get(K key) {
			V value = current.get(key);
			if (value == null) {
				value = previous.remove(key);
				if (value != null) put(key, value);
			}
			return value;
		}

		void put(K key, V value) {
			if (current.size() >= LIMIT) {
				previous = current;
				current = new HashMap<>();
			}
			current.put(key, value);
		}

		void clear() {
			current.clear();
			previous.clear();
		}
	}
}
