package com.footdablit2310.footlib.mixin.client;

import net.neoforged.neoforge.client.model.obj.ObjModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ObjModel.ModelGroup.class, remap = false)
public abstract class ObjModelModelGroupMixin {
    @Inject(method = "addQuads", at = @At("HEAD"), remap = false)
    private void footlib$pushGroupIndex(CallbackInfo ci) {
        ObjPartIndexStack.push(((AnimatableObjPart) this).footlib$getAnimPartIndex());
    }

    @Inject(method = "addQuads", at = @At("RETURN"), remap = false)
    private void footlib$popGroupIndex(CallbackInfo ci) {
        ObjPartIndexStack.pop();
    }
}
