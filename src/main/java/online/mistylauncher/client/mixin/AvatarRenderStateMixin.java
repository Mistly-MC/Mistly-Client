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

package online.mistylauncher.client.mixin;

//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.HatHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** The Misty hat in the player render state, and the cosmetics only Mistly Client has. */
@Mixin(AvatarRenderState.class)
abstract class AvatarRenderStateMixin implements HatHolder {
	@Unique
	private Cosmetic misty$hat = Cosmetic.NONE;

	@Override
	public Cosmetic misty$hat() {
		return this.misty$hat;
	}

	@Override
	public void misty$setHat(final Cosmetic hat) {
		this.misty$hat = hat;
	}

	@Unique
	private @org.jspecify.annotations.Nullable String misty$wings;
	@Unique
	private int misty$minime;
	@Unique
	private @org.jspecify.annotations.Nullable String misty$minimeSkin;
	@Unique
	private online.mistylauncher.client.features.Emotes.@org.jspecify.annotations.Nullable Playing misty$emote;

	@Override
	public @org.jspecify.annotations.Nullable String misty$wings() {
		return this.misty$wings;
	}

	@Override
	public void misty$setWings(final @org.jspecify.annotations.Nullable String tint) {
		this.misty$wings = tint;
	}

	@Override
	public int misty$minime() {
		return this.misty$minime;
	}

	@Override
	public void misty$setMinime(final int side) {
		this.misty$minime = side;
	}

	@Override
	public @org.jspecify.annotations.Nullable String misty$minimeSkin() {
		return this.misty$minimeSkin;
	}

	@Override
	public void misty$setMinimeSkin(final @org.jspecify.annotations.Nullable String name) {
		this.misty$minimeSkin = name;
	}

	@Override
	public online.mistylauncher.client.features.Emotes.@org.jspecify.annotations.Nullable Playing misty$emote() {
		return this.misty$emote;
	}

	@Override
	public void misty$setEmote(final online.mistylauncher.client.features.Emotes.@org.jspecify.annotations.Nullable Playing emote) {
		this.misty$emote = emote;
	}

	@Unique
	private net.minecraft.world.phys.@org.jspecify.annotations.Nullable Vec3 misty$offset;

	@Override
	public net.minecraft.world.phys.@org.jspecify.annotations.Nullable Vec3 misty$offset() {
		return this.misty$offset;
	}

	@Override
	public void misty$setOffset(final net.minecraft.world.phys.@org.jspecify.annotations.Nullable Vec3 offset) {
		this.misty$offset = offset;
	}
}
//?} else if forge {
/*import org.spongepowered.asm.mixin.Mixin;

// No player render state before 1.21.2: the hat is read from the player (see CloudHatLayer).
// Forge's annotation processor wants a target that exists: an empty mixin on the player renderer
@Mixin(net.minecraft.client.renderer.entity.player.PlayerRenderer.class)
abstract class AvatarRenderStateMixin {
}
*///?} else {
/*import org.spongepowered.asm.mixin.Mixin;

// No player render state before 1.21.2: the hat is read from the player (see CloudHatLayer).
// Skipped by MistyMixinPlugin: its target is not in this version.
@Mixin(targets = "net.minecraft.client.renderer.entity.state.PlayerRenderState")
abstract class AvatarRenderStateMixin {
}
*///?}
