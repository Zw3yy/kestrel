package kestrelmod.client.mixin.memory;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeDefinition;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.core.Direction;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Entity models often contain the same cube, and many renderers build the same model again. */
@Mixin(CubeDefinition.class)
abstract class CubeDefinitionMixin {
	/** Bounded by the number of different cubes in all models. Reloading resources reuses the entries. */
	@Unique
	private static final ConcurrentHashMap<List<Object>, ModelPart.Cube> kestrel$CUBES = new ConcurrentHashMap<>();

	@Shadow
	@Final
	private Vector3fc origin;
	@Shadow
	@Final
	private Vector3fc dimensions;
	@Shadow
	@Final
	private CubeDeformation grow;
	@Shadow
	@Final
	private boolean mirror;
	@Shadow
	@Final
	private UVPair texCoord;
	@Shadow
	@Final
	private UVPair texScale;
	@Shadow
	@Final
	private Set<Direction> visibleFaces;

	@WrapMethod(method = "bake")
	private ModelPart.Cube kestrel$shareCube(int texScaleX, int texScaleY, Operation<ModelPart.Cube> original) {
		CubeDeformationAccessor growth = (CubeDeformationAccessor) grow;
		List<Object> key = List.of(origin.x(), origin.y(), origin.z(), dimensions.x(), dimensions.y(), dimensions.z(),
				growth.kestrel$growX(), growth.kestrel$growY(), growth.kestrel$growZ(), mirror,
				texCoord.u(), texCoord.v(), texScaleX * texScale.u(), texScaleY * texScale.v(), Set.copyOf(visibleFaces));
		return kestrel$CUBES.computeIfAbsent(key, k -> original.call(texScaleX, texScaleY));
	}
}
