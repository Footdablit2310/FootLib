package com.footdablit2310.footlib.api.animation;

import com.footdablit2310.footlib.FootLib;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Client resource cache for animation JSON files located at
 * assets/<modid>/animation/<blockid>.json.
 */
public final class AnimationManager implements ResourceManagerReloadListener {
    public static final AnimationManager INSTANCE = new AnimationManager();
    private volatile Map<ResourceLocation, Map<String, AnimationDefinition>> definitions = Map.of();

    private AnimationManager() {}

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        Map<ResourceLocation, Map<String, AnimationDefinition>> loaded = new HashMap<>();

        // Resource locations for assets/<namespace>/<path>.json are represented as
        // <namespace>:<path>. The animation prefix selects JSON resources inside the animation directory
        // resources such as assets/examplemod:my_block.json.
        resourceManager.listResources("animation", id ->
                id.getPath().endsWith(".json")
        ).forEach((resourceId, resource) -> loadOne(resourceId, resource, loaded));

        definitions = Map.copyOf(loaded);
        FootLib.LOGGER.info("Loaded animation definitions for {} block resources", loaded.size());
    }

    private static void loadOne(
            ResourceLocation resourceId,
            Resource resource,
            Map<ResourceLocation, Map<String, AnimationDefinition>> loaded
    ) {
        String path = resourceId.getPath();
        String blockPath = path.substring("animation/".length(), path.length() - ".json".length());
        ResourceLocation blockId = ResourceLocation.fromNamespaceAndPath(
                resourceId.getNamespace(), blockPath
        );
        try (Reader reader = resource.openAsReader()) {
            loaded.put(blockId, AnimationJsonLoader.parse(
                    JsonParser.parseReader(reader).getAsJsonObject()
            ));
        } catch (Exception exception) {
            FootLib.LOGGER.error("Failed to load animation definitions from {}", resourceId, exception);
        }
    }

    public static AnimationDefinition get(BlockState state, String animationName) {
        if (animationName == null || animationName.isBlank()) return null;
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return INSTANCE.definitions.getOrDefault(blockId, Map.of()).get(animationName);
    }
}
