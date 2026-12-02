package com.footdablit2310.footlib.mixin.client;

import net.neoforged.neoforge.client.model.obj.ObjModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.atomic.AtomicInteger;

@Mixin(value = ObjModel.class, remap = false)
public abstract class ObjModelMixin {
    @Inject(method = "parse", at = @At("RETURN"), remap = false)
    private static void footlib$assignPartIndices(CallbackInfoReturnable<ObjModel> cir) {
        ObjModel model = cir.getReturnValue();
        AtomicInteger nextIndex = new AtomicInteger();
        for (ObjModel.ModelGroup group : ((ObjModelAccessor) model).footlib$getParts().values()) {
            assignRecursively(group, nextIndex);
        }
    }

    private static void assignRecursively(ObjModel.ModelObject part, AtomicInteger nextIndex) {
        AnimatableObjPart indexed = (AnimatableObjPart) part;
        indexed.footlib$setAnimPartIndex(nextIndex.getAndIncrement());

        if (part instanceof ObjModel.ModelGroup group) {
            for (ObjModel.ModelObject child :
                    ((ObjModelModelGroupAccessor) group).footlib$getParts().values()) {
                assignRecursively(child, nextIndex);
            }
        }
    }
}
