package com.footdablit2310.footlib.mixin.client;

import com.footdablit2310.footlib.api.animation.obj.AnimatableObjMaterial;
import com.footdablit2310.footlib.client.obj.ObjPartIndexStack;
import net.neoforged.neoforge.client.model.obj.ObjMaterialLibrary.Material;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.neoforged.neoforge.client.model.obj.ObjModel$ModelMesh", remap = false)
public abstract class ObjModelModelMeshMixin {
    @Shadow @Nullable public Material mat;

    @Inject(method = "addQuads", at = @At("HEAD"), remap = false)
    private void footlib$pushMaterialIndex(CallbackInfo ci) {
        int index = mat instanceof AnimatableObjMaterial animated
                ? animated.footlib$getAnimPartIndex()
                : -1;
        ObjPartIndexStack.push(index);
    }

    @Inject(method = "addQuads", at = @At("RETURN"), remap = false)
    private void footlib$popMaterialIndex(CallbackInfo ci) {
        ObjPartIndexStack.pop();
    }
}
