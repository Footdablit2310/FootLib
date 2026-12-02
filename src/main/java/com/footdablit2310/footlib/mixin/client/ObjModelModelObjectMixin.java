package com.footdablit2310.footlib.mixin.client;

import com.footdablit2310.footlib.api.animation.obj.AnimatableObjPart;
import net.neoforged.neoforge.client.model.IModelBuilder;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.obj.ObjModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

@Mixin(targets = "net.neoforged.neoforge.client.model.obj.ObjModel$ModelObject")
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

    @Inject(method = "addQuads", at = @At("HEAD"))
    private void footlib$enterPart(
            IGeometryBakingContext owner,
            IModelBuilder<?> modelBuilder,
            ModelBaker baker,
            Function<Material, TextureAtlasSprite> spriteGetter,
            ModelState modelTransform,
            CallbackInfo ci
    ) {
        ObjPartIndexStack.enterPart(footlib$animPartIndex);
    }

    @Inject(method = "addQuads", at = @At("RETURN"))
    private void footlib$leavePart(
            IGeometryBakingContext owner,
            IModelBuilder<?> modelBuilder,
            ModelBaker baker,
            Function<Material, TextureAtlasSprite> spriteGetter,
            ModelState modelTransform,
            CallbackInfo ci
    ) {
        ObjPartIndexStack.leavePart();
    }
}
