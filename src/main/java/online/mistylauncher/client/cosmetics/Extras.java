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

package online.mistylauncher.client.cosmetics;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.Identifier;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.config.LauncherLink;
import online.mistylauncher.client.config.MistyConfig;
import org.jspecify.annotations.Nullable;

/**
 * What you wear, and the cosmetics made in Blockbench for the Misty site: the hats drawn from a
 * shape (bunny ears, Christmas hat, witch hat), the mist wings and the Minime. The outfit is
 * shared with the launcher and the Misty site ({@link LauncherLink}); what this account may not
 * wear is left out ({@link Allowed}). They move as on the site ({@link ExtrasLayer} draws them).
 */
public final class Extras {
	/** The colours of the mist wings, as on the Misty site: Mistly's first. */
	public static final String[] TINTS = {"misty", "crimson", "amethyst", "jade", "gold", "shadow", "snow"};
	/** The main colour of each (its membrane's), for the wardrobe. */
	public static final int[] SWATCHES = {0xFF5B8CF0, 0xFFA01A37, 0xFF8A3FD0, 0xFF1F9E66, 0xFFD0951F, 0xFF34344A, 0xFFD6DEEC};

	static final Identifier BUNNY_TEXTURE = MistyClient.id("textures/entity/bunny_ears.png");
	static final Identifier CHRISTMAS_HAT_TEXTURE = MistyClient.id("textures/entity/christmas_hat.png");
	static final Identifier WITCH_HAT_TEXTURE = MistyClient.id("textures/entity/witch_hat.png");

	/** The shape of a hat drawn from one (the cloud has its own layer), null for the others. */
	static Shapes.@Nullable Shape hatShape(final Cosmetic hat) {
		return switch (hat) {
			case BUNNY -> Shapes.BUNNY_EARS;
			case CHRISTMAS_HAT -> Shapes.CHRISTMAS_HAT;
			case WITCH_HAT -> Shapes.WITCH_HAT;
			default -> null;
		};
	}

	static Identifier hatTexture(final Cosmetic hat) {
		return switch (hat) {
			case CHRISTMAS_HAT -> CHRISTMAS_HAT_TEXTURE;
			case WITCH_HAT -> WITCH_HAT_TEXTURE;
			default -> BUNNY_TEXTURE;
		};
	}

	private Extras() {
	}

	/** A colour of the wings, Mistly's when it is not one of them. */
	public static String tint(final @Nullable String tint) {
		for (String known : TINTS) {
			if (known.equals(tint)) {
				return known;
			}
		}
		return TINTS[0];
	}

	/** The texture of each colour of wings, made once (asked for each frame for every player wearing them). */
	private static final java.util.Map<String, Identifier> WINGS_TEXTURES = new java.util.concurrent.ConcurrentHashMap<>();

	static Identifier wingsTexture(final String tint) {
		return WINGS_TEXTURES.computeIfAbsent(tint(tint), known -> MistyClient.id("textures/entity/wings/" + known + ".png"));
	}

	/** What you wear on the back and the head, without what this account may not wear. */
	public static Outfit outfit() {
		MistyConfig config = MistyClient.config();
		if (config.bunny) {
			// the bunny ears were kept apart before the launcher knew them: now a hat like the others
			config.bunny = false;
			config.save();
			LauncherLink.equip(Cosmetic.Slot.HAT, Cosmetic.BUNNY);
		}
		Outfit outfit = LauncherLink.outfit();
		return new Outfit(Allowed.filter(outfit.back()), Allowed.filter(outfit.hat()));
	}

	/** What you wear in {@code slot}. */
	public static Cosmetic worn(final Cosmetic.Slot slot) {
		MistyConfig config = MistyClient.config();
		return switch (slot) {
			case WINGS -> Allowed.filter(config.wings ? Cosmetic.WINGS : Cosmetic.NONE);
			case PET -> Allowed.filter(config.minime ? Cosmetic.MINIME : Cosmetic.NONE);
			case BACK, HAT, NONE -> outfit().in(slot);
		};
	}

	/** Puts on a cosmetic from the wardrobe ({@code NONE}: takes off what is worn in {@code slot}). */
	public static void equip(final Cosmetic.Slot slot, final Cosmetic chosen) {
		MistyConfig config = MistyClient.config();
		switch (slot) {
			case WINGS -> {
				config.wings = chosen == Cosmetic.WINGS;
				config.save();
				LauncherLink.changed();
			}
			case PET -> {
				config.minime = chosen == Cosmetic.MINIME;
				config.save();
				LauncherLink.changed();
			}
			case BACK, HAT -> LauncherLink.equip(slot, chosen);
			case NONE -> {
			}
		}
	}

	/** A setting of the wings or the Minime changed in the wardrobe (colour, shoulder, skin): saved and shared. */
	public static void changed() {
		MistyClient.config().save();
		LauncherLink.changed();
	}

	/** The colour of your wings, null: you wear none (or the cosmetics are turned off). */
	public static @Nullable String wings() {
		MistyConfig config = MistyClient.config();
		return config.cosmetics && config.wings && Allowed.has(Cosmetic.WINGS) ? tint(config.wingsTint) : null;
	}

	/** The shoulder your Minime sits on: 1 the left, -1 the right, 0 none. */
	public static int minime() {
		MistyConfig config = MistyClient.config();
		return config.cosmetics && config.minime && Allowed.has(Cosmetic.MINIME) ? (config.minimeRight ? -1 : 1) : 0;
	}

	// ── how they move, as on the Misty site (its angles turned to the game's model space) ──

	/** The wings beat slowly (faster and wider while flying), folding back; their lower lobe follows a little late. */
	static void flap(final Shapes.Baked wings, final float ageInTicks, final boolean flying) {
		float t = ageInTicks / 20.0F;
		float speed = flying ? 6.0F : 2.2F;
		float amplitude = flying ? 0.8F : 0.35F;
		for (String side : new String[] {"wing_left", "wing_right"}) {
			float rest = wings.rest(side).yRot();
			wings.part(side).yRot = rest + Math.signum(rest) * amplitude * (0.5F + 0.5F * (float)Math.sin(t * speed));
			float tip = wings.rest(side + "_tip").zRot();
			wings.part(side + "_tip").zRot = tip + Math.signum(tip) * amplitude * 0.4F * (0.5F + 0.5F * (float)Math.sin(t * speed - 0.7F));
		}
	}

	/** The ears quiver. */
	static void quiver(final Shapes.Baked ears, final float ageInTicks) {
		float t = ageInTicks / 20.0F;
		String[] sides = {"ear_left", "ear_right"};
		for (int i = 0; i < sides.length; i++) {
			ears.part(sides[i]).zRot = ears.rest(sides[i]).zRot() + (float)Math.sin(t * 2.2F + i * 1.3F) * 0.05F;
		}
	}

	/** Where the Minime sits, from the body's pivot (the neck), in pixels: its hips over the shoulder, a little outwards and back. */
	static final float MINIME_X = 7.0F;
	static final float MINIME_Y = -0.4F;
	static final float MINIME_Z = 0.6F;
	static final float MINIME_SCALE = 0.38F;

	/**
	 * The Minime astride the shoulder: its legs apart hanging in front, its arms resting on them
	 * and swaying a little, its head looking outwards, away from yours. {@code side}: 1 the left, -1 the right.
	 */
	static void sit(final ModelPart head, final ModelPart rightArm, final ModelPart leftArm, final ModelPart rightLeg, final ModelPart leftLeg,
		final float ageInTicks, final int side) {
		float t = ageInTicks / 20.0F;
		rightLeg.xRot = -1.25F;
		leftLeg.xRot = -1.25F;
		rightLeg.yRot = 0.0F;
		leftLeg.yRot = 0.0F;
		rightLeg.zRot = 0.38F;
		leftLeg.zRot = -0.38F;
		float sway = (float)Math.sin(t * 2.0F) * 0.06F;
		rightArm.xRot = -0.75F + sway;
		leftArm.xRot = -0.75F + sway;
		rightArm.yRot = 0.0F;
		leftArm.yRot = 0.0F;
		rightArm.zRot = 0.12F;
		leftArm.zRot = -0.12F;
		head.xRot = 0.0F;
		head.yRot = -((float)Math.sin(t * 0.8F) * 0.2F + side * 0.2F);
		head.zRot = side * 0.05F;
	}
}
