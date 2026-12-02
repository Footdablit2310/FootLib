package com.footdablit2310.footlib.mixin.client;

import com.footdablit2310.footlib.FootLib;
import com.footdablit2310.footlib.api.animation.obj.AnimatableObjMaterial;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.neoforged.neoforge.client.model.obj.ObjLoader;
import net.neoforged.neoforge.client.model.obj.ObjMaterialLibrary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mixin(value = ObjLoader.class, remap = false)
public abstract class ObjLoaderMtlMixin {
    private static final Pattern ANIMATION_INDEX =
            Pattern.compile("#\\s*animPartIndex\\s+(-?\\d+)\\s*");

    @Inject(method = "loadMaterialLibrary", at = @At("RETURN"), remap = false)
    private void footlib$readAnimationPartIndices(
            ResourceLocation location,
            CallbackInfoReturnable<ObjMaterialLibrary> cir
    ) {
        ObjMaterialLibrary library = cir.getReturnValue();
        if (library == null) return;

        try {
            Resource resource = Minecraft.getInstance().getResourceManager()
                    .getResource(location).orElse(null);
            if (resource == null) return;

            Map<String, ObjMaterialLibrary.Material> materials =
                    ((ObjMaterialLibraryAccessor) library).footlib$getMaterials();

            String currentMaterial = null;
            int pendingIndex = -1;

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.open(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.stripLeading();

                    if (trimmed.startsWith("#")) {
                        Matcher matcher = ANIMATION_INDEX.matcher(trimmed);
                        if (matcher.matches()) {
                            int index = Integer.parseInt(matcher.group(1));
                            if (index < -1) {
                                FootLib.LOGGER.warn(
                                        "Ignoring invalid animPartIndex {} in {} (valid values are -1 or greater)",
                                        index, location
                                );
                            } else if (currentMaterial == null) {
                                // A comment before newmtl applies to the next material.
                                pendingIndex = index;
                            } else {
                                // A comment inside a material definition applies to it.
                                setIndex(materials, currentMaterial, index, location);
                            }
                        }
                        continue;
                    }

                    String[] tokens = trimmed.split("\\s+", 2);
                    if (tokens.length == 0 || !tokens[0].equals("newmtl")) continue;

                    currentMaterial = tokens.length > 1 ? tokens[1].trim() : "";
                    if (pendingIndex != -1) {
                        setIndex(materials, currentMaterial, pendingIndex, location);
                    }
                    pendingIndex = -1;
                }
            }
        } catch (Exception exception) {
            FootLib.LOGGER.error("Failed to read FootLib animation indices from MTL {}", location, exception);
        }
    }

    private static void setIndex(
            Map<String, ObjMaterialLibrary.Material> materials,
            String materialName,
            int index,
            ResourceLocation location
    ) {
        ObjMaterialLibrary.Material material = materials.get(materialName);
        if (material == null) {
            FootLib.LOGGER.warn(
                    "MTL {} declares animPartIndex for unknown material '{}'",
                    location, materialName
            );
            return;
        }
        ((AnimatableObjMaterial) material).footlib$setAnimPartIndex(index);
    }
}
