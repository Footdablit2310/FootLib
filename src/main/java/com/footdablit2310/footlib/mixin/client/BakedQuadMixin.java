package com.footdablit2310.footlib.mixin.client;

import com.footdablit2310.footlib.api.animation.obj.AnimatableBakedQuad;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BakedQuad.class)
public abstract class BakedQuadMixin implements AnimatableBakedQuad {
    @Unique
    private int footlib$animPartIndex = -1;

    @Override
    public int footlib$getAnimPartIndex() {
        return footlib$animPartIndex;
    }

    @Override
    public void footlib$setAnimPartIndex(int index) {
        footlib$animPartIndex = index;
    }
}
