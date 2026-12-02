package com.footdablit2310.footlib.mixin.client;

import com.google.common.collect.Multimap;
import net.neoforged.neoforge.client.model.obj.ObjModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.neoforged.neoforge.client.model.obj.ObjModel$ModelGroup")
public interface ObjModelModelGroupAccessor {
    @Accessor("parts")
    Multimap<String, ObjModel.ModelObject> footlib$getParts();
}
