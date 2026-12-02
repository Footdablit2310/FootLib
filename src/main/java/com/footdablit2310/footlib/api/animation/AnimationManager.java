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

public final class AnimationManager implements ResourceManagerReloadListener {
    public static final AnimationManager INSTANCE = new AnimationManager();
    private volatile Map<ResourceLocation, Map<String, AnimationDefinition>> definitions = Map.of();

    private AnimationManager() {}

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        Map<ResourceLocation, Map<String, AnimationDefinition>> loaded = new HashMap<>();

        resourceManager.listResources("", id ->
                id.getPath().endsWith(".json") && !id.getPath().contains("/")
        ).forEach((resourceId, resource) -> {
            String path = resourceId.getPath();
            String blockPath = path.substring(0, path.length() - ".json".length());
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
        });

        definitions = Map.copyOf(loaded);
        FootLib.LOGGER.info("Loaded animation definitions for {} block resources", loaded.size());
    }

    public static AnimationDefinition get(BlockState state, String animationName) {
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return INSTANCE.definitions.getOrDefault(blockId, Map.of()).get(animationName);
    }
}
