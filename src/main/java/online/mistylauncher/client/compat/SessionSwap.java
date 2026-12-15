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

package online.mistylauncher.client.compat;

//? if >=26.1 {
import com.mojang.authlib.minecraft.UserApiService;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.Proxy;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.util.Util;
import online.mistylauncher.client.MistyClient;
//?}

/**
 * Changes the account the game plays with, without a restart: the session ({@code user}), the
 * Mojang services bound to its token (chat signing keys, chat reports, account properties) and the
 * profile, as Minecraft sets them when it starts. Only from 26.1: the game is no longer obfuscated,
 * so its fields keep these names when it runs; older versions don't offer the change.
 *
 * <p>Only from the menus (no world open): a server keeps the session it was joined with.
 */
public final class SessionSwap {
	//? if >=26.1 {
	public static final boolean SUPPORTED = true;
	//?} else {
	/*public static final boolean SUPPORTED = false;
	*///?}

	private SessionSwap() {
	}

	/** Plays with this account from now on (offline: an account without Microsoft); false: nothing changed. */
	public static boolean swap(final String name, final java.util.UUID id, final String token, final String xuid, final boolean offline) {
		//? if >=26.1 {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level != null) {
			return false;
		}
		try {
			// everything first, then the fields: a failure leaves the old session whole
			User user = new User(name, id, token, xuid.isEmpty() ? Optional.empty() : Optional.of(xuid), Optional.empty());
			// an offline account has no Microsoft token: the game's offline services, as when it starts so
			UserApiService api = offline ? UserApiService.OFFLINE : userApi(minecraft.getProxy(), token);
			CompletableFuture<UserApiService.UserProperties> properties = CompletableFuture.supplyAsync(() -> {
				try {
					return api.fetchProperties();
				} catch (Exception e) {
					return UserApiService.OFFLINE_PROPERTIES;
				}
			}, Util.nonCriticalIoPool());
			Object session = minecraft.services().sessionService();
			Method fetch = session.getClass().getMethod("fetchProfile", UUID.class, boolean.class);
			fetch.setAccessible(true);
			CompletableFuture<Object> profile = CompletableFuture.supplyAsync(() -> {
				try {
					return fetch.invoke(session, id, true);
				} catch (ReflectiveOperationException e) {
					return null;
				}
			}, Util.nonCriticalIoPool());
			ProfileKeyPairManager keys = ProfileKeyPairManager.create(api, user, minecraft.gameDirectory.toPath());
			ReportingContext reports = ReportingContext.create(ReportEnvironment.local(), api);
			Field[] fields = {field("user"), field("userApiService"), field("userPropertiesFuture"), field("profileFuture"), field("profileKeyPairManager"), field("reportingContext")};
			Object[] values = {user, api, properties, profile, keys, reports};
			for (int i = 0; i < fields.length; i++) {
				fields[i].set(minecraft, values[i]);
			}
			return true;
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			MistyClient.LOG.warn("Mistly: the session could not be changed", e);
			return false;
		}
		//?} else {
		/*return false;
		*///?}
	}

	//? if >=26.1 {
	private static Field field(final String name) throws NoSuchFieldException {
		Field field = Minecraft.class.getDeclaredField(name);
		field.setAccessible(true);
		return field;
	}

	/**
	 * The user API of this token, from the authlib of this version: Yggdrasil before 26.3, then the
	 * services discovery, which also takes the game's version from 26.4 (as Minecraft creates it).
	 */
	private static UserApiService userApi(final Proxy proxy, final String token) throws ReflectiveOperationException {
		Object services;
		try {
			Class<?> discovery = Class.forName("com.mojang.authlib.services.MinecraftServicesDiscoveryService");
			try {
				Object version = Class.forName("net.minecraft.SharedConstants").getMethod("getCurrentVersion").invoke(null);
				String id = (String) Class.forName("net.minecraft.WorldVersion").getMethod("id").invoke(version);
				services = discovery.getMethod("create", Proxy.class, boolean.class, String.class).invoke(null, proxy, true, id);
			} catch (NoSuchMethodException e) {
				services = discovery.getMethod("create", Proxy.class, boolean.class).invoke(null, proxy, true);
			}
		} catch (ClassNotFoundException e) {
			Class<?> yggdrasil = Class.forName("com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService");
			services = yggdrasil.getConstructor(Proxy.class).newInstance(proxy);
		}
		return (UserApiService) services.getClass().getMethod("createUserApiService", String.class).invoke(services, token);
	}
	//?}
}
