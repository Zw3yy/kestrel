package kestrelmod.client.mixin.memory;

import net.minecraft.client.model.geom.builders.CubeDeformation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CubeDeformation.class)
public interface CubeDeformationAccessor {
	@Accessor("growX")
	float kestrel$growX();

	@Accessor("growY")
	float kestrel$growY();

	@Accessor("growZ")
	float kestrel$growZ();
}
