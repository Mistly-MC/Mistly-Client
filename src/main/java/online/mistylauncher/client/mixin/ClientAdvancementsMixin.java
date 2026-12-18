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

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import online.mistylauncher.client.achievements.Achievements;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The advancements the server says you just got. Not the ones of the first packet of a world
 * (it lists what was got before): only those done by this packet and not before it.
 *
 * <p>"Before" counts only the advancements in the tree: one taken away (revoked, then hidden) is
 * out of the tree but keeps its old progress, done, until it comes back.
 */
@Mixin(ClientAdvancements.class)
abstract class ClientAdvancementsMixin {
	//? if >=1.20.2 {
	@Shadow @Final private Map<net.minecraft.advancements.AdvancementHolder, AdvancementProgress> progress;
	@Shadow @Final private net.minecraft.advancements.AdvancementTree tree;
	//?} else {
	/*@Shadow @Final private Map<net.minecraft.advancements.Advancement, AdvancementProgress> progress;
	@Shadow @Final private net.minecraft.advancements.AdvancementList advancements;
	*///?}
	@Unique private Set<String> misty$doneBefore;

	@Inject(method = "update", at = @At("HEAD"))
	private void misty$before(final ClientboundUpdateAdvancementsPacket packet, final CallbackInfo ci) {
		this.misty$doneBefore = packet.shouldReset() ? null : this.misty$done();
	}

	@Inject(method = "update", at = @At("RETURN"))
	private void misty$after(final ClientboundUpdateAdvancementsPacket packet, final CallbackInfo ci) {
		Set<String> before = this.misty$doneBefore;
		this.misty$doneBefore = null;
		if (before == null) {
			return;
		}
		Set<String> changed = new HashSet<>();
		//? if >=26.3 {
		packet.progress().keySet().forEach(id -> changed.add(id.toString()));
		//?} else {
		/*packet.getProgress().keySet().forEach(id -> changed.add(id.toString()));
		*///?}
		for (String id : this.misty$done()) {
			if (changed.contains(id) && !before.contains(id)) {
				Achievements.earned(id);
			}
		}
	}

	/** The ids of the advancements of the tree that are done. */
	@Unique
	private Set<String> misty$done() {
		Set<String> done = new HashSet<>();
		this.progress.forEach((advancement, progress) -> {
			//? if >=1.20.2 {
			if (progress.isDone() && this.tree.get(advancement) != null) {
				done.add(advancement.id().toString());
			}
			//?} else {
			/*if (progress.isDone() && this.advancements.get(advancement.getId()) != null) {
				done.add(advancement.getId().toString());
			}
			*///?}
		});
		return done;
	}
}
