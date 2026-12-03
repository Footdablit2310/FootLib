package com.footdablit2310.footlib.mixin.client;

import com.footdablit2310.footlib.api.animation.obj.AnimatableBakedQuad;
import com.footdablit2310.footlib.client.obj.ObjPartIndexStack;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.obj.ObjModel;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ObjModel.class, remap = false)
public abstract class ObjModelMakeQuadMixin {
    @Inject(method = "makeQuad", at = @At("RETURN"), remap = false)
    private void footlib$setPartIndex(@NotNull CallbackInfoReturnable<Pair<BakedQuad, Direction>> cir) {
        Pair<BakedQuad, Direction> result = cir.getReturnValue();
        if (result != null && result.getLeft() instanceof AnimatableBakedQuad indexed) {
            indexed.footlib$setAnimPartIndex(ObjPartIndexStack.current());
        }
    }
}
