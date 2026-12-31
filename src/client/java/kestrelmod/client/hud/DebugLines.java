package kestrelmod.client.hud;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import kestrelmod.Kestrel;
import net.minecraft.client.gui.components.debug.DebugFact;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.network.chat.Component;

/** Gathers vanilla's F3 values 20 times per second and repeats them on the frames in between. */
public final class DebugLines {
	private static final long REFRESH_NS = 50_000_000L;
	private static final Map<DebugScreenEntry, Recorded> ENTRIES = new IdentityHashMap<>();
	private static final Set<DebugScreenEntry> UNSUPPORTED = Collections.newSetFromMap(new IdentityHashMap<>());
	private static Object lastLevel;

	private DebugLines() {
	}

	public static void display(DebugScreenEntry entry, DebugScreenDisplayer output, Object level, Consumer<DebugScreenDisplayer> gather) {
		if (!entry.getClass().getName().startsWith("net.minecraft.") || UNSUPPORTED.contains(entry)) {
			gather.accept(output);
			return;
		}
		if (level != lastLevel) {
			ENTRIES.clear();
			lastLevel = level;
		}

		long now = System.nanoTime();
		Recorded recorded = ENTRIES.get(entry);
		if (recorded == null || now - recorded.time >= REFRESH_NS) {
			try {
				recorded = record(now, output, gather);
			} catch (ClassCastException e) {
				// Another mod needs the real output object. Nothing was shown yet, so simply start over with it.
				Kestrel.LOGGER.warn("F3 entry {} is not compatible with fastHud, updating it every frame", entry.getClass().getName(), e);
				UNSUPPORTED.add(entry);
				gather.accept(output);
				return;
			}
			ENTRIES.put(entry, recorded);
		}
		for (Call call : recorded.calls) call.repeat(output);
	}

	/**
	 * Mods may add interfaces to the output object and use them in vanilla entries, as Sodium does. The
	 * recorder therefore implements whatever the real one does.
	 */
	private static Recorded record(long now, DebugScreenDisplayer output, Consumer<DebugScreenDisplayer> gather) {
		List<Call> calls = new ArrayList<>();
		Object recorder = Proxy.newProxyInstance(DebugLines.class.getClassLoader(), output.getClass().getInterfaces(), (proxy, method, args) -> {
			if (method.getReturnType() != void.class) return invoke(method, output, args);
			Object[] kept = args == null ? new Object[0] : args.clone();
			for (int i = 0; i < kept.length; i++) {
				if (kept[i] instanceof Collection<?> lines) kept[i] = new ArrayList<>(lines);
			}
			if (method.getName().equals("addFactToGroup") && kept[2] instanceof Consumer<?>) {
				@SuppressWarnings("unchecked")
				Consumer<DebugFact> builder = (Consumer<DebugFact>) kept[2];
				DebugFact built = new DebugFact();
				builder.accept(built);
				Component result = built.result();
				kept[2] = (Consumer<DebugFact>) fact -> ((SharedFact) fact).kestrel$setResult(result);
			}
			calls.add(new Call(method, kept));
			return null;
		});
		gather.accept((DebugScreenDisplayer) recorder);
		return new Recorded(now, calls);
	}

	private static Object invoke(Method method, Object target, Object[] args) {
		try {
			return method.invoke(target, args);
		} catch (InvocationTargetException e) {
			if (e.getCause() instanceof RuntimeException cause) throw cause;
			if (e.getCause() instanceof Error cause) throw cause;
			throw new IllegalStateException(e.getCause());
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private record Call(Method method, Object[] args) {
		void repeat(DebugScreenDisplayer output) {
			invoke(method, output, args);
		}
	}

	private record Recorded(long time, List<Call> calls) {
	}
}
