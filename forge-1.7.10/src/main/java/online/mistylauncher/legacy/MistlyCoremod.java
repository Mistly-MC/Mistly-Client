package online.mistylauncher.legacy;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import java.util.Map;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.Mixins;

/**
 * Starts Mixin (shipped in the jar) and gives it the mod's mixins, before the game loads. On
 * 1.7.10 a jar with a tweak class is not loaded as a mod: Mixin is started from this coremod
 * instead, and the jar stays a mod (FMLCorePluginContainsFMLMod).
 */
@IFMLLoadingPlugin.MCVersion("1.7.10")
@IFMLLoadingPlugin.Name("Mistly Client")
public final class MistlyCoremod implements IFMLLoadingPlugin {
	public MistlyCoremod() {
		MixinBootstrap.init();
		Mixins.addConfiguration("mixins.mistlyclient.json");
	}

	@Override
	public String[] getASMTransformerClass() {
		return new String[0];
	}

	@Override
	public String getModContainerClass() {
		return null;
	}

	@Override
	public String getSetupClass() {
		return null;
	}

	@Override
	public void injectData(final Map<String, Object> data) {
	}

	@Override
	public String getAccessTransformerClass() {
		return null;
	}
}
