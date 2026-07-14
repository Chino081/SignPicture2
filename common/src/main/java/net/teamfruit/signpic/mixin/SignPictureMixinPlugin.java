package net.teamfruit.signpic.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class SignPictureMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".SodiumBlockRendererMixin") || mixinClassName.endsWith(".SodiumBlockRenderContextAccessor")) {
            return isModLoaded("sodium");
        }
        if (mixinClassName.endsWith(".IndigoAltModelBlockRendererMixin")) {
            return isModLoaded("fabric-renderer-indigo");
        }
        return true;
    }

    private static boolean isModLoaded(String modId) {
        try {
            Class<?> loaderClass = Class.forName("net.fabricmc.loader.api.FabricLoader");
            Object loader = loaderClass.getMethod("getInstance").invoke(null);
            return (boolean) loaderClass.getMethod("isModLoaded", String.class).invoke(loader, modId);
        } catch (ReflectiveOperationException | LinkageError ignored) {
        }

        try {
            Class<?> modListClass = Class.forName("net.neoforged.fml.loading.LoadingModList");
            Object modList = modListClass.getMethod("get").invoke(null);
            return modListClass.getMethod("getModFileById", String.class).invoke(modList, modId) != null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
