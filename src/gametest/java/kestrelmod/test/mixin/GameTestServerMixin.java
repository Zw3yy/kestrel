package kestrelmod.test.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The test server normally has a flat world. The terrain test needs a real one, with structures. */
@Mixin(GameTestServer.class)
abstract class GameTestServerMixin {
	/** Every dimension three times, so that the same place can be generated in different ways. */
	@Unique
	private static final ResourceKey<WorldPreset> TERRAIN = ResourceKey.create(Registries.WORLD_PRESET, Identifier.fromNamespaceAndPath("kestrel-test", "terrain"));

	@ModifyExpressionValue(method = "*", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target = "Lnet/minecraft/world/level/levelgen/presets/WorldPresets;FLAT_ALL_DIMENSIONS:Lnet/minecraft/resources/ResourceKey;"))
	private static ResourceKey<WorldPreset> normalWorld(ResourceKey<WorldPreset> flat) {
		return System.getenv("KESTREL_TERRAIN") == null ? flat : TERRAIN;
	}

	@ModifyExpressionValue(method = "*", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target = "Lnet/minecraft/gametest/framework/GameTestServer;WORLD_OPTIONS:Lnet/minecraft/world/level/levelgen/WorldOptions;"))
	private static WorldOptions withStructures(WorldOptions options) {
		return System.getenv("KESTREL_TERRAIN") == null ? options : new WorldOptions(20261231L, true, false);
	}
}
