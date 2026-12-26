//  ███╗   ███╗██╗███████╗████████╗██╗     ██╗   ██╗
//  ████╗ ████║██║██╔════╝╚══██╔══╝██║     ╚██╗ ██╔╝
//  ██╔████╔██║██║███████╗   ██║   ██║      ╚████╔╝
//  ██║╚██╔╝██║██║╚════██║   ██║   ██║       ╚██╔╝
//  ██║ ╚═╝ ██║██║███████║   ██║   ███████╗   ██║
//  ╚═╝     ╚═╝╚═╝╚══════╝   ╚═╝   ╚══════╝   ╚═╝
//
//  Mistly Client · https://mistly.cc
//  Code : https://github.com/Mistly-MC/Mistly-Client
//  Discord : https://discord.mistly.cc
//  Contact : hi@mistly.cc
//  Misty License 1.0 : free to use, modify and share, not to sell (LICENSE.txt)

package online.mistylauncher.legacy;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Map;
import net.minecraft.launchwrapper.Launch;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.Mixins;

/**
 * Starts Mixin (shipped in the jar) and gives it the mod's mixins, before the game loads. On
 * 1.7.10 a jar with a tweak class is not loaded as a mod: Mixin is started from this coremod
 * instead, and the jar stays a mod (FMLCorePluginContainsFMLMod).
 *
 * <p>Forge puts a coremod's jar on the game's class loader only, while Mixin has some of its
 * classes loaded by the class loader above it (it expects to be on the Java classpath, as in
 * development): without the jar there, Mixin does not find its own classes and the game stops at
 * start. So the jar is added to that class loader too, and all of Mixin is loaded from there.
 */
@IFMLLoadingPlugin.MCVersion("1.7.10")
@IFMLLoadingPlugin.Name("Mistly Client")
// after Forge has turned the game's obfuscated names into its own (DeobfuscationTransformer, 1000)
@IFMLLoadingPlugin.SortingIndex(1001)
public final class MistlyCoremod implements IFMLLoadingPlugin {
	public MistlyCoremod() {
		onJavaClasspath();
		Start.mixin();
	}

	/** The mod's jar on the class loader above the game's (Java 8: a URLClassLoader). */
	private static void onJavaClasspath() {
		try {
			URL jar = MistlyCoremod.class.getProtectionDomain().getCodeSource().getLocation();
			ClassLoader parent = Launch.classLoader.getClass().getClassLoader();
			if (parent instanceof URLClassLoader) {
				Method addURL = URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
				addURL.setAccessible(true);
				addURL.invoke(parent, jar);
			}
			Launch.classLoader.addClassLoaderExclusion("org.spongepowered.");
		} catch (ReflectiveOperationException | RuntimeException e) {
			throw new IllegalStateException("Mistly Client: Mixin cannot be loaded", e);
		}
	}

	/** Apart, so that no Mixin class is loaded before the jar is on the Java classpath. */
	private static final class Start {
		static void mixin() {
			MixinBootstrap.init();
			Mixins.addConfiguration("mixins.mistlyclient.json");
			Mixins.addConfiguration("mixins.mistlyclient.loading.json");
		}
	}

	// Mixin's transformer once more, now after the renaming: the last one registered is the one that
	// works, and it must see the names its refmap gives (SRG), not the obfuscated ones
	@Override
	public String[] getASMTransformerClass() {
		return new String[] {"org.spongepowered.asm.mixin.transformer.Proxy"};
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
