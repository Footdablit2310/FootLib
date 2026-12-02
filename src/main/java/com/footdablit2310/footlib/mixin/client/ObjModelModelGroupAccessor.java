package com.footdablit2310.footlib.mixin.client;

import com.google.common.collect.Multimap;
import net.neoforged.neoforge.client.model.obj.ObjModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ObjModel.ModelGroup.class, remap = false)
public interface ObjModelModelGroupAccessor {
    @Accessor(value = "parts", remap = false)
    Multimap<String, ObjModel.ModelObject> footlib$getParts();
}
