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
    private static final Pattern ANIMATION_INDEX_PATTERN =
            Pattern.compile("animPartIndex\\s+(-?\\d+)\\s*");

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

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.open(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

                    String[] tokens = trimmed.split("\\s+", 2);
                    if (tokens[0].equals("newmtl")) {
                        currentMaterial = tokens.length > 1 ? tokens[1].trim() : "";
                        continue;
                    }

                    if (!tokens[0].equals("animPartIndex")) continue;
                    if (currentMaterial == null || currentMaterial.isEmpty()) {
                        FootLib.LOGGER.warn("Ignoring animPartIndex outside a material in {}", location);
                        continue;
                    }

                    Matcher matcher = ANIMATION_INDEX_PATTERN.matcher(trimmed);
                    if (!matcher.matches()) {
                        FootLib.LOGGER.warn("Ignoring malformed animPartIndex declaration '{}' in {}", trimmed, location);
                        continue;
                    }

                    try {
                        int index = Integer.parseInt(matcher.group(1));
                        if (index < -1) {
                            FootLib.LOGGER.warn(
                                    "Ignoring invalid animPartIndex {} for material '{}' in {} (valid values are -1 or greater)",
                                    index, currentMaterial, location
                            );
                            continue;
                        }
                        footlib$setIndex(materials, currentMaterial, index, location);
                    } catch (NumberFormatException exception) {
                        FootLib.LOGGER.warn("Ignoring out-of-range animPartIndex in {}: {}", location, trimmed);
                    }
                }
            }
        } catch (Exception exception) {
            FootLib.LOGGER.error("Failed to read FootLib animation indices from MTL {}", location, exception);
        }
    }

    private static void footlib$setIndex(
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
