package com.footdablit2310.footlib.mixin.client;

import com.google.common.collect.Multimap;
import net.neoforged.neoforge.client.model.obj.ObjModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ObjModel.class, remap = false)
public interface ObjModelAccessor {
    @Accessor(value = "parts", remap = false)
    Multimap<String, ObjModel.ModelGroup> footlib$getParts();
}
