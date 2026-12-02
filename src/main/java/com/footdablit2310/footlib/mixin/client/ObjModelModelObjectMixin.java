package com.footdablit2310.footlib.mixin.client;

import net.neoforged.neoforge.client.model.obj.ObjModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ObjModel.ModelObject.class, remap = false)
public abstract class ObjModelModelObjectMixin implements AnimatableObjPart {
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

    @Inject(method = "addQuads", at = @At("HEAD"), remap = false)
    private void footlib$pushPartIndex(CallbackInfo ci) {
        ObjPartIndexStack.push(footlib$animPartIndex);
    }

    @Inject(method = "addQuads", at = @At("RETURN"), remap = false)
    private void footlib$popPartIndex(CallbackInfo ci) {
        ObjPartIndexStack.pop();
    }
}
