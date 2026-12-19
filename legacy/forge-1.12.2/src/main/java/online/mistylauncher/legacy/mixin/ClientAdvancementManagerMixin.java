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

package online.mistylauncher.legacy.mixin;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementList;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.multiplayer.ClientAdvancementManager;
import net.minecraft.network.play.server.SPacketAdvancementInfo;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.achievements.Achievements;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The advancements the server says you just got. Not the ones of the first packet of a world
 * (it lists what was got before): only those done by this packet and not before it. "Before"
 * counts only the advancements in the tree: one taken away keeps its old progress until it comes
 * back.
 */
@Mixin(ClientAdvancementManager.class)
abstract class ClientAdvancementManagerMixin {
	@Shadow @Final private AdvancementList advancementList;
	@Shadow @Final private Map<Advancement, AdvancementProgress> advancementToProgress;
	private Set<String> misty$doneBefore;

	@Inject(method = "read", at = @At("HEAD"))
	private void misty$before(final SPacketAdvancementInfo packet, final CallbackInfo ci) {
		this.misty$doneBefore = packet.isFirstSync() ? null : this.misty$done();
	}

	@Inject(method = "read", at = @At("RETURN"))
	private void misty$after(final SPacketAdvancementInfo packet, final CallbackInfo ci) {
		Set<String> before = this.misty$doneBefore;
		this.misty$doneBefore = null;
		if (before == null) {
			return;
		}
		Set<String> changed = new HashSet<String>();
		for (ResourceLocation id : packet.getProgressUpdates().keySet()) {
			changed.add(id.toString());
		}
		for (String id : this.misty$done()) {
			if (changed.contains(id) && !before.contains(id)) {
				Achievements.earned(id);
			}
		}
	}

	/** The ids of the advancements of the tree that are done. */
	private Set<String> misty$done() {
		Set<String> done = new HashSet<String>();
		for (Map.Entry<Advancement, AdvancementProgress> entry : this.advancementToProgress.entrySet()) {
			if (entry.getValue().isDone() && this.advancementList.getAdvancement(entry.getKey().getId()) != null) {
				done.add(entry.getKey().getId().toString());
			}
		}
		return done;
	}
}
