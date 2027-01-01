package kestrelmod.mixin.chunk;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Queue;
import java.util.SequencedMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import kestrelmod.Kestrel;
import kestrelmod.chunk.RegionScan;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.StreamTagVisitor;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.IOWorker;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionFileStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Before terrain is made, vanilla looks for chunks from before Minecraft 1.18 nearby. It asks for all 1024 chunks of a
 * region one after another, each time waiting behind everything that is being saved, while no terrain can be made.
 * Here one question finds out which chunks exist at all, and those are looked at many at a time.
 */
@Mixin(IOWorker.class)
abstract class IOWorkerMixin implements RegionScan {
	/** How long other reads and writes may have to wait for the search before it lets them go first. */
	@Unique
	private static final long KESTREL_TURN_NANOS = 2_000_000;

	@Shadow
	@Final
	private RegionFileStorage storage;
	/** Only used by the worker's own thread. */
	@Shadow
	@Final
	private SequencedMap<ChunkPos, ?> pendingWrites;

	@Shadow
	private CompletableFuture<BitSet> getOrCreateOldDataForRegion(int regionX, int regionZ) {
		throw new AssertionError();
	}

	@Shadow
	private boolean isOldChunk(CompoundTag tag) {
		throw new AssertionError();
	}

	@Shadow
	private <T> CompletableFuture<T> submitTask(Supplier<T> task) {
		throw new AssertionError();
	}

	@Shadow
	public abstract CompletableFuture<Void> scanChunk(ChunkPos pos, StreamTagVisitor visitor);

	@Override
	public void kestrel$prepareRegion(ChunkPos pos) {
		getOrCreateOldDataForRegion(pos.getRegionX(), pos.getRegionZ());
	}

	@WrapMethod(method = "createOldDataForRegion")
	private CompletableFuture<BitSet> kestrel$onlyExisting(int regionX, int regionZ, Operation<CompletableFuture<BitSet>> original) {
		if (!Kestrel.CONFIG.fastChunkLoading) return original.call(regionX, regionZ);
		return submitTask(() -> kestrel$existing(regionX, regionZ)).thenCompose(existing -> kestrel$scan(existing, new BitSet()));
	}

	@Unique
	private Queue<ChunkPos> kestrel$existing(int regionX, int regionZ) {
		ChunkPos first = ChunkPos.minFromRegion(regionX, regionZ);
		RegionFile file = null;
		boolean unknown = false;
		try {
			file = ((RegionFileStorageAccessor) (Object) storage).kestrel$regionFile(first, false);
		} catch (Exception e) {
			// Then every chunk is tried, like in vanilla.
			unknown = true;
		}
		Queue<ChunkPos> existing = new ArrayDeque<>();
		if (file == null && !unknown && pendingWrites.isEmpty()) return existing;
		for (int z = 0; z < 32; z++) {
			for (int x = 0; x < 32; x++) {
				ChunkPos pos = new ChunkPos(first.x() + x, first.z() + z);
				if (unknown || file != null && file.hasChunk(pos) || pendingWrites.containsKey(pos)) existing.add(pos);
			}
		}
		return existing;
	}

	/** Looks at some of the chunks, and continues after the reads and writes that came in meanwhile. */
	@Unique
	private CompletableFuture<BitSet> kestrel$scan(Queue<ChunkPos> remaining, BitSet old) {
		if (remaining.isEmpty()) return CompletableFuture.completedFuture(old);
		return submitTask(() -> {
			long end = System.nanoTime() + KESTREL_TURN_NANOS;
			CompletableFuture<Void> waiting = CompletableFuture.completedFuture(null);
			do {
				ChunkPos pos = remaining.remove();
				CollectFields fields = new CollectFields(new FieldSelector(IntTag.TYPE, "DataVersion"), new FieldSelector(CompoundTag.TYPE, "blending_data"));
				if (pendingWrites.containsKey(pos)) {
					// Not on the disk yet. Vanilla knows how to read it.
					waiting = waiting.thenCombine(scanChunk(pos, fields).handle((done, error) -> {
						if (error == null) kestrel$check(pos, fields, old);
						return null;
					}), (a, b) -> null);
					continue;
				}
				try {
					storage.scanChunk(pos, fields);
					kestrel$check(pos, fields, old);
				} catch (Exception e) {
					Kestrel.LOGGER.warn("Failed to scan chunk {}", pos, e);
				}
			} while (!remaining.isEmpty() && System.nanoTime() < end);
			return waiting;
		}).thenCompose(waiting -> waiting).thenCompose(done -> kestrel$scan(remaining, old));
	}

	@Unique
	private void kestrel$check(ChunkPos pos, CollectFields fields, BitSet old) {
		if (fields.getResult() instanceof CompoundTag tag && isOldChunk(tag)) old.set(pos.getRegionLocalZ() * 32 + pos.getRegionLocalX());
	}
}
