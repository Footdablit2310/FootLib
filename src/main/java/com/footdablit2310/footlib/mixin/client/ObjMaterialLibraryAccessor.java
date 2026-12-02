package com.footdablit2310.footlib.mixin.client;

import net.neoforged.neoforge.client.model.obj.ObjMaterialLibrary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(value = ObjMaterialLibrary.class, remap = false)
public interface ObjMaterialLibraryAccessor {
    @Accessor(value = "materials", remap = false)
    Map<String, ObjMaterialLibrary.Material> footlib$getMaterials();
}
