package com.footdablit2310.footlib.mixin.client;

import com.footdablit2310.footlib.api.animation.obj.AnimatableObjMaterial;
import net.neoforged.neoforge.client.model.obj.ObjMaterialLibrary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = ObjMaterialLibrary.Material.class, remap = false)
public abstract class ObjMaterialMixin implements AnimatableObjMaterial {
    @Unique
    private int footlib$animPartIndex;

    @org.spongepowered.asm.mixin.injection.Inject(method = "<init>", at = @org.spongepowered.asm.mixin.injection.At("RETURN"), remap = false)
    private void footlib$initializeAnimationIndex(String name, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        footlib$animPartIndex = -1;
    }

    @Override
    public int footlib$getAnimPartIndex() {
        return footlib$animPartIndex;
    }

    @Override
    public void footlib$setAnimPartIndex(int index) {
        footlib$animPartIndex = index;
    }
}
