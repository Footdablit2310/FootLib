package com.footdablit2310.footlib.mixin.client;

import net.neoforged.neoforge.client.model.IModelBuilder;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.obj.ObjModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

@Mixin(targets = "net.neoforged.neoforge.client.model.obj.ObjModel$ModelObject")
public abstract class ObjModelModelObjectMixin {
    @Inject(method = "addQuads", at = @At("HEAD"))
    private void footlib$enterPart(
            IGeometryBakingContext owner,
            IModelBuilder<?> modelBuilder,
            ModelBaker baker,
            Function<Material, TextureAtlasSprite> spriteGetter,
            ModelState modelTransform,
            CallbackInfo ci
    ) {
        ObjPartIndexStack.enterPart();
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
