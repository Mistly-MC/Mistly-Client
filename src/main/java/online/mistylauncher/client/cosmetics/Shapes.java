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

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
//? if >=1.17 {
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
//?}
import online.mistylauncher.client.draw.Model;
import online.mistylauncher.client.wear.DarkShades;

/**
 * The shapes of the cosmetics made in Blockbench for the Misty site (public/models/*.bbmodel),
 * written here in the game's model space: y down, the neck at 0, the front towards -z (the
 * Blockbench model turned half a turn around z: x and y the other way, the rotations around x
 * and y too). Each cube is a part of its own, turned around its own pivot as in Blockbench.
 */
final class Shapes {
	/** A part: its parent (-1: none), its name ("" for a cube's own part), its pivot from its parent's and its rotation (radians). */
	record Part(int parent, String name, float x, float y, float z, float xRot, float yRot, float zRot) {
	}

	/** A cube of a part: its texture offset (box UV, mirrored or not), its corner from the part's pivot and its size. */
	record Box(int part, int u, int v, boolean mirror, float x, float y, float z, float w, float h, float d) {
	}

	record Shape(int textureWidth, int textureHeight, Part[] parts, Box[] boxes) {
		/** The index of the part named {@code name}. */
		int index(final String name) {
			for (int i = 0; i < this.parts.length; i++) {
				if (this.parts[i].name().equals(name)) {
					return i;
				}
			}
			throw new IllegalArgumentException(name);
		}
	}

	/** A shape made into the game's model parts: its root (at the pivot of what it is worn on) and every part, by index. */
	record Baked(Shape shape, ModelPart root, ModelPart[] parts) {
		ModelPart part(final String name) {
			return this.parts[this.shape.index(name)];
		}

		/** The rotation the part was made with. */
		Part rest(final String name) {
			return this.shape.parts()[this.shape.index(name)];
		}
	}

	private Shapes() {
	}

	/** Mist wings (mist_wings.bbmodel): on the body, the neck at 0. */
	static final Shape WINGS = new Shape(128, 128, new Part[] {
		new Part(-1, "wing_left", -1.5F, 2F, 2.2F, 0F, 0.17453F, 0F),
		new Part(0, "wing_left_tip", -7.5F, -2.5F, 0F, 0F, 0F, 0.05236F),
		new Part(1, "", 0F, 0F, 0F, 0F, 0F, 0F),
		new Part(1, "", 0F, -0.3F, 1.2F, 0F, 0F, -0.13963F),
		new Part(1, "", -6.93188F, 0.67421F, 1.2F, 0F, 0F, -0.27925F),
		new Part(0, "", 0F, 0F, 0F, 0F, 0F, 0F),
		new Part(0, "", 0F, 0F, 1.1F, 0F, 0F, 0.61087F),
		new Part(0, "", -3.27661F, -2.29431F, 1.3F, 0F, 0F, 0.7854F),
		new Part(0, "", -3.27661F, -2.29431F, 1.3F, 0F, 0F, 1.309F),
		new Part(0, "", -4.31188F, -6.15801F, 1.3F, 0F, 0F, 1.13446F),
		new Part(0, "", -3.27661F, -2.29431F, 1.3F, 0F, 0F, 0.69813F),
		new Part(0, "", -7.10683F, -5.50824F, 1.3F, 0F, 0F, 0.5236F),
		new Part(0, "", -3.27661F, -2.29431F, 1.3F, 0F, 0F, 0.13963F),
		new Part(0, "", -9.21822F, -3.12934F, 1.3F, 0F, 0F, -0.03491F),
		new Part(0, "", -3.27661F, -2.29431F, 1.3F, 0F, 0F, -0.38397F),
		new Part(0, "", -9.7669F, 0.32794F, 1.3F, 0F, 0F, -0.55851F),
		new Part(0, "", -3.27661F, -2.29431F, 1.3F, 0F, 0F, -0.83776F),
		new Part(0, "", -7.96052F, 2.90771F, 1.3F, 0F, 0F, -0.97738F),
		new Part(0, "", -3.27661F, -2.29431F, 1.3F, 0F, 0F, -1.309F),
		new Part(0, "", -4.82952F, 3.50125F, 1.3F, 0F, 0F, -1.41372F),
		new Part(0, "", -3.27661F, -2.29431F, 1.2F, 0F, 0F, 0.11917F),
		new Part(-1, "wing_right", 1.5F, 2F, 2.2F, 0F, -0.17453F, 0F),
		new Part(21, "wing_right_tip", 7.5F, -2.5F, 0F, 0F, 0F, -0.05236F),
		new Part(22, "", 0F, 0F, 0F, 0F, 0F, 0F),
		new Part(22, "", 0F, -0.3F, 1.2F, 0F, 0F, 0.13963F),
		new Part(22, "", 6.93188F, 0.67421F, 1.2F, 0F, 0F, 0.27925F),
		new Part(21, "", 0F, 0F, 0F, 0F, 0F, 0F),
		new Part(21, "", 0F, 0F, 1.1F, 0F, 0F, -0.61087F),
		new Part(21, "", 3.27661F, -2.29431F, 1.3F, 0F, 0F, -0.7854F),
		new Part(21, "", 3.27661F, -2.29431F, 1.3F, 0F, 0F, -1.309F),
		new Part(21, "", 4.31188F, -6.15801F, 1.3F, 0F, 0F, -1.13446F),
		new Part(21, "", 3.27661F, -2.29431F, 1.3F, 0F, 0F, -0.69813F),
		new Part(21, "", 7.10683F, -5.50824F, 1.3F, 0F, 0F, -0.5236F),
		new Part(21, "", 3.27661F, -2.29431F, 1.3F, 0F, 0F, -0.13963F),
		new Part(21, "", 9.21822F, -3.12934F, 1.3F, 0F, 0F, 0.03491F),
		new Part(21, "", 3.27661F, -2.29431F, 1.3F, 0F, 0F, 0.38397F),
		new Part(21, "", 9.7669F, 0.32794F, 1.3F, 0F, 0F, 0.55851F),
		new Part(21, "", 3.27661F, -2.29431F, 1.3F, 0F, 0F, 0.83776F),
		new Part(21, "", 7.96052F, 2.90771F, 1.3F, 0F, 0F, 0.97738F),
		new Part(21, "", 3.27661F, -2.29431F, 1.3F, 0F, 0F, 1.309F),
		new Part(21, "", 4.82952F, 3.50125F, 1.3F, 0F, 0F, 1.41372F),
		new Part(21, "", 3.27661F, -2.29431F, 1.2F, 0F, 0F, -0.11917F),
	}, new Box[] {
		new Box(2, 20, 0, false, -8F, -0.5F, 0.05F, 8F, 10F, 0F),
		new Box(3, 40, 45, false, -7F, -0.5F, -0.5F, 7F, 1F, 1F),
		new Box(4, 57, 45, false, -2F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(5, 0, 0, false, -8.5F, -3F, 0F, 9F, 10F, 0F),
		new Box(6, 0, 40, false, -4F, -1F, -1F, 4F, 2F, 2F),
		new Box(7, 13, 40, false, -1F, -1F, -1F, 2F, 2F, 2F),
		new Box(8, 22, 40, false, -4F, -0.5F, -0.5F, 4F, 1F, 1F),
		new Box(9, 33, 40, false, -2F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(10, 40, 40, false, -5F, -0.5F, -0.5F, 5F, 1F, 1F),
		new Box(11, 53, 40, false, -2F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(12, 60, 40, false, -6F, -0.5F, -0.5F, 6F, 1F, 1F),
		new Box(13, 75, 40, false, -2F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(14, 82, 40, false, -7F, -0.5F, -0.5F, 7F, 1F, 1F),
		new Box(15, 99, 40, false, -2F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(16, 106, 40, false, -7F, -0.5F, -0.5F, 7F, 1F, 1F),
		new Box(17, 0, 45, false, -2F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(18, 7, 45, false, -6F, -0.5F, -0.5F, 6F, 1F, 1F),
		new Box(19, 22, 45, false, -2F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(20, 29, 45, false, -4F, -0.5F, -0.5F, 4F, 1F, 1F),
		new Box(23, 20, 0, true, 0F, -0.5F, 0.05F, 8F, 10F, 0F),
		new Box(24, 40, 45, true, 0F, -0.5F, -0.5F, 7F, 1F, 1F),
		new Box(25, 57, 45, true, 0F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(26, 0, 0, true, -0.5F, -3F, 0F, 9F, 10F, 0F),
		new Box(27, 0, 40, true, 0F, -1F, -1F, 4F, 2F, 2F),
		new Box(28, 13, 40, true, -1F, -1F, -1F, 2F, 2F, 2F),
		new Box(29, 22, 40, true, 0F, -0.5F, -0.5F, 4F, 1F, 1F),
		new Box(30, 33, 40, true, 0F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(31, 40, 40, true, 0F, -0.5F, -0.5F, 5F, 1F, 1F),
		new Box(32, 53, 40, true, 0F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(33, 60, 40, true, 0F, -0.5F, -0.5F, 6F, 1F, 1F),
		new Box(34, 75, 40, true, 0F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(35, 82, 40, true, 0F, -0.5F, -0.5F, 7F, 1F, 1F),
		new Box(36, 99, 40, true, 0F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(37, 106, 40, true, 0F, -0.5F, -0.5F, 7F, 1F, 1F),
		new Box(38, 0, 45, true, 0F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(39, 7, 45, true, 0F, -0.5F, -0.5F, 6F, 1F, 1F),
		new Box(40, 22, 45, true, 0F, -0.5F, -0.5F, 2F, 1F, 1F),
		new Box(41, 29, 45, true, 0F, -0.5F, -0.5F, 4F, 1F, 1F),
	});

	/** Bunny ears (bunny_ears.bbmodel): on the head, the neck at 0 (the top of the head at -8). */
	static final Shape BUNNY_EARS = new Shape(64, 64, new Part[] {
		new Part(-1, "bunny_ears", 0F, -8F, 0F, 0F, 0F, 0F),
		new Part(0, "ear_left", 2.6F, 0F, 0.5F, 0.13963F, 0F, 0.24435F),
		new Part(1, "", 0F, 0F, 0F, 0F, 0F, 0F),
		new Part(1, "", 0F, -7F, 0F, 0.24435F, 0F, 0F),
		new Part(1, "", 0F, 0F, 0F, 0F, 0F, 0F),
		new Part(0, "ear_right", -2.6F, 0F, 0.5F, 0.13963F, 0F, -0.24435F),
		new Part(5, "", 0F, 0F, 0F, 0F, 0F, 0F),
		new Part(5, "", 0F, -7F, 0F, 0.24435F, 0F, 0F),
		new Part(5, "", 0F, 0F, 0F, 0F, 0F, 0F),
	}, new Box[] {
		new Box(2, 0, 0, false, -2F, -7F, -0.5F, 4F, 7F, 1F),
		new Box(3, 0, 9, false, -2F, -6F, -0.5F, 4F, 6F, 1F),
		new Box(4, 32, 0, false, -2.5F, -0.5F, -1F, 5F, 1F, 2F),
		new Box(6, 16, 0, false, -2F, -7F, -0.5F, 4F, 7F, 1F),
		new Box(7, 16, 9, false, -2F, -6F, -0.5F, 4F, 6F, 1F),
		new Box(8, 32, 4, false, -2.5F, -0.5F, -1F, 5F, 1F, 2F),
	});

	/** Christmas hat (christmas_hat.bbmodel): on the head, the neck at 0. */
	static final Shape CHRISTMAS_HAT = new Shape(64, 32, new Part[] {
		new Part(-1, "christmas_hat", 0F, 0F, 0F, 0F, 0F, 0F),
		new Part(0, "brim", 0F, -6F, 0F, 0F, 0F, 0F),
		new Part(0, "body", 0F, -6F, 0F, -0.08727F, 0F, -0.17453F),
		new Part(0, "top", 0F, -6F, 0F, -0.34907F, 0F, -0.2618F),
		new Part(0, "tip", 0F, -6F, 0F, 0.2618F, 0F, 0F),
		new Part(0, "pompom", 0F, -6F, 0F, 0F, -0.17453F, 0F),
	}, new Box[] {
		new Box(1, 0, 0, false, -5F, -3F, -5F, 10F, 3F, 10F),
		new Box(2, 0, 19, false, -4.04742F, -5.77254F, -4.67227F, 9F, 4F, 9F),
		new Box(3, 36, 23, false, -3.1589F, -7.78139F, -3.69072F, 6F, 3F, 6F),
		new Box(4, 56, 6, false, -5.5F, -4.44769F, 3.99311F, 2F, 5F, 2F),
		new Box(5, 52, 0, false, -4.85425F, -1.5F, 3.88095F, 3F, 3F, 3F),
	});

	/** Witch hat (witch_hat.bbmodel): on the head, the neck at 0. */
	static final Shape WITCH_HAT = new Shape(64, 64, new Part[] {
		new Part(-1, "witch_hat", 0F, 0F, 0F, 0F, 0F, 0F),
		new Part(0, "brim", 0F, -7F, 0F, 0F, -0.08727F, 0.08727F),
		new Part(0, "cone_base", 0F, -7F, 0F, -0.08727F, 0F, 0.17453F),
		new Part(0, "cone_mid", 0F, -7F, 0F, -0.2618F, 0F, -0.2618F),
		new Part(0, "tip", 0F, -7F, 0F, -0.43633F, 0F, -1.22173F),
		new Part(0, "buckle", 0F, -7F, 0F, -0.08727F, 0F, 0F),
	}, new Box[] {
		new Box(1, 0, 0, false, -6.00198F, -2.04359F, -6.00182F, 12F, 2F, 12F),
		new Box(2, 0, 14, false, -3.30241F, -6.17767F, -3.20565F, 6F, 5F, 6F),
		new Box(3, 24, 14, false, -0.2862F, -8.15947F, -3.27221F, 5F, 4F, 5F),
		new Box(4, 44, 14, false, 5.54459F, -6.32418F, -1.66775F, 3F, 4F, 3F),
		new Box(5, 0, 25, false, -1.5F, -4.18925F, -3.61742F, 4F, 3F, 1F),
	});

	/**
	 * Demon wings: on the body, the neck at 0, the part names of the mist wings (they beat the same
	 * way; their tip, at the wrist, holds nothing: the wing is one piece, no gap can open in it).
	 * One membrane a side, its scalloped edge drawn in the texture, and the bones in 3D over it:
	 * the arm rising to the wrist, a claw there leaning outwards, and three fingers hanging from
	 * it, longer towards the outside, each ending in a claw.
	 */
	static final Shape DEMON_WINGS = new Shape(64, 64, new Part[] {
		new Part(-1, "wing_left", -1F, 1F, 2.4F, 0F, 0.3F, 0.05F),
		new Part(0, "wing_left_tip", -11F, -4.5F, 0F, 0F, 0F, 0F),
		new Part(0, "", 0F, 1.5F, 0F, 0F, 0F, 0.4996F),
		new Part(0, "", 0F, 1.5F, 0F, 0F, 0F, 0F),
		new Part(0, "", -11F, -4.5F, 0F, 0F, 0F, 0F),
		new Part(0, "", -11F, -4.5F, 0F, 0F, 0F, -0.919F),
		new Part(0, "", -11F, -4.5F, 0F, 0F, 0F, -1.367F),
		new Part(0, "", -11F, -4.5F, 0F, 0F, 0F, -1.865F),
		new Part(0, "", -11F, -4.5F, 0F, 0F, 0F, -0.7F),
		new Part(-1, "wing_right", 1F, 1F, 2.4F, 0F, -0.3F, -0.05F),
		new Part(9, "wing_right_tip", 11F, -4.5F, 0F, 0F, 0F, 0F),
		new Part(9, "", 0F, 1.5F, 0F, 0F, 0F, -0.4996F),
		new Part(9, "", 0F, 1.5F, 0F, 0F, 0F, 0F),
		new Part(9, "", 11F, -4.5F, 0F, 0F, 0F, 0F),
		new Part(9, "", 11F, -4.5F, 0F, 0F, 0F, 0.919F),
		new Part(9, "", 11F, -4.5F, 0F, 0F, 0F, 1.367F),
		new Part(9, "", 11F, -4.5F, 0F, 0F, 0F, 1.865F),
		new Part(9, "", 11F, -4.5F, 0F, 0F, 0F, 0.7F),
	}, new Box[] {
		new Box(0, 0, 0, false, -20F, -7F, 0F, 20F, 20F, 0F),
		new Box(2, 0, 41, false, -12F, -1F, -1F, 12F, 2F, 2F),
		new Box(3, 32, 41, false, -1.5F, -1.5F, -1.5F, 3F, 3F, 3F),
		new Box(4, 46, 41, false, -1F, -1F, -1F, 2F, 2F, 2F),
		new Box(8, 56, 41, false, -0.5F, -3F, -0.5F, 1F, 2F, 1F),
		new Box(5, 0, 47, false, -14F, -0.5F, -0.5F, 14F, 1F, 1F),
		new Box(5, 56, 45, false, -15F, -0.5F, -0.5F, 1F, 1F, 1F),
		new Box(6, 0, 50, false, -15F, -0.5F, -0.5F, 15F, 1F, 1F),
		new Box(6, 56, 45, false, -16F, -0.5F, -0.5F, 1F, 1F, 1F),
		new Box(7, 0, 53, false, -17F, -0.5F, -0.5F, 17F, 1F, 1F),
		new Box(7, 56, 45, false, -18F, -0.5F, -0.5F, 1F, 1F, 1F),
		new Box(9, 0, 0, true, 0F, -7F, 0F, 20F, 20F, 0F),
		new Box(11, 0, 41, true, 0F, -1F, -1F, 12F, 2F, 2F),
		new Box(12, 32, 41, true, -1.5F, -1.5F, -1.5F, 3F, 3F, 3F),
		new Box(13, 46, 41, true, -1F, -1F, -1F, 2F, 2F, 2F),
		new Box(17, 56, 41, true, -0.5F, -3F, -0.5F, 1F, 2F, 1F),
		new Box(14, 0, 47, true, 0F, -0.5F, -0.5F, 14F, 1F, 1F),
		new Box(14, 56, 45, true, 14F, -0.5F, -0.5F, 1F, 1F, 1F),
		new Box(15, 0, 50, true, 0F, -0.5F, -0.5F, 15F, 1F, 1F),
		new Box(15, 56, 45, true, 15F, -0.5F, -0.5F, 1F, 1F, 1F),
		new Box(16, 0, 53, true, 0F, -0.5F, -0.5F, 17F, 1F, 1F),
		new Box(16, 56, 45, true, 17F, -0.5F, -0.5F, 1F, 1F, 1F),
	});

	/**
	 * Demon horns: on the head, the neck at 0; four segments a side, outwards and then back. Each
	 * segment's sizes have the same fraction, so the older versions (whole sizes only) make them
	 * the same, grown on every side.
	 */
	static final Shape DEMON_HORNS = new Shape(32, 32, new Part[] {
		new Part(-1, "demon_horns", 0F, -8F, 0F, 0F, 0F, 0F),
		new Part(0, "horn_left", -2.5F, 0F, -1F, -0.25F, 0F, -0.35F),
		new Part(1, "", 0F, -2.5F, 0F, -0.4F, 0F, -0.3F),
		new Part(2, "", 0F, -2F, 0F, -0.5F, 0F, -0.15F),
		new Part(3, "", 0F, -2.5F, 0F, -0.6F, 0F, 0.1F),
		new Part(0, "horn_right", 2.5F, 0F, -1F, -0.25F, 0F, 0.35F),
		new Part(5, "", 0F, -2.5F, 0F, -0.4F, 0F, 0.3F),
		new Part(6, "", 0F, -2F, 0F, -0.5F, 0F, 0.15F),
		new Part(7, "", 0F, -2.5F, 0F, -0.6F, 0F, -0.1F),
	}, new Box[] {
		new Box(1, 0, 0, false, -1.25F, -2.5F, -1.25F, 2.5F, 2.5F, 2.5F),
		new Box(2, 0, 6, false, -1F, -2F, -1F, 2F, 2F, 2F),
		new Box(3, 0, 11, false, -0.75F, -2.5F, -0.75F, 1.5F, 2.5F, 1.5F),
		new Box(4, 0, 15, false, -0.5F, -2F, -0.5F, 1F, 2F, 1F),
		new Box(5, 0, 0, true, -1.25F, -2.5F, -1.25F, 2.5F, 2.5F, 2.5F),
		new Box(6, 0, 6, true, -1F, -2F, -1F, 2F, 2F, 2F),
		new Box(7, 0, 11, true, -0.75F, -2.5F, -0.75F, 1.5F, 2.5F, 1.5F),
		new Box(8, 0, 15, true, -0.5F, -2F, -0.5F, 1F, 2F, 1F),
	});

	/**
	 * Angel wings: the frame of the demon wings (they beat the same way), a panel of feathers a side
	 * drawn in the texture, rising over the shoulder, and over it the feathers in 3D, sweeping
	 * down and out, the longest outside, the arm along the top with its golden edge.
	 */
	static final Shape ANGEL_WINGS = new Shape(64, 64, new Part[] {
		new Part(-1, "wing_left", -1F, 1F, 2.4F, 0F, 0.3F, 0.05F),
		new Part(0, "wing_left_tip", -10F, -6.5F, 0F, 0F, 0F, 0F),
		new Part(0, "", 0F, 1F, 0F, 0F, 0F, 0.6F),
		new Part(0, "", 0F, 1F, 0F, 0F, 0F, 0F),
		new Part(0, "", -10.8333F, -4.89474F, 0F, 0F, 0F, -1.1113F),
		new Part(0, "", -9.75F, -4.47368F, 0F, 0F, 0F, -1.1891F),
		new Part(0, "", -8.33333F, -3.77193F, 0F, 0F, 0F, -1.2634F),
		new Part(0, "", -6.66667F, -2.78947F, 0F, 0F, 0F, -1.3463F),
		new Part(0, "", -4.83333F, -1.52632F, 0F, 0F, 0F, -1.4564F),
		new Part(0, "", -2.83333F, 0.01754F, 0F, 0F, 0F, -1.6235F),
		new Part(-1, "wing_right", 1F, 1F, 2.4F, 0F, -0.3F, -0.05F),
		new Part(10, "wing_right_tip", 10F, -6.5F, 0F, 0F, 0F, 0F),
		new Part(10, "", 0F, 1F, 0F, 0F, 0F, -0.6F),
		new Part(10, "", 0F, 1F, 0F, 0F, 0F, 0F),
		new Part(10, "", 10.8333F, -4.89474F, 0F, 0F, 0F, 1.1113F),
		new Part(10, "", 9.75F, -4.47368F, 0F, 0F, 0F, 1.1891F),
		new Part(10, "", 8.33333F, -3.77193F, 0F, 0F, 0F, 1.2634F),
		new Part(10, "", 6.66667F, -2.78947F, 0F, 0F, 0F, 1.3463F),
		new Part(10, "", 4.83333F, -1.52632F, 0F, 0F, 0F, 1.4564F),
		new Part(10, "", 2.83333F, 0.01754F, 0F, 0F, 0F, 1.6235F),
	}, new Box[] {
		new Box(0, 0, 0, false, -20F, -7F, 0F, 20F, 20F, 0F),
		new Box(2, 0, 55, false, -12F, -1F, -1F, 12F, 2F, 2F),
		new Box(3, 40, 55, false, -1.5F, -1.5F, -1.5F, 3F, 3F, 3F),
		new Box(4, 0, 30, false, -18F, -1F, -0.5F, 18F, 2F, 1F),
		new Box(5, 0, 34, false, -16F, -1F, -0.5F, 16F, 2F, 1F),
		new Box(6, 0, 38, false, -13F, -1F, -0.5F, 13F, 2F, 1F),
		new Box(7, 0, 42, false, -11F, -1F, -0.5F, 11F, 2F, 1F),
		new Box(8, 0, 46, false, -8F, -1F, -0.5F, 8F, 2F, 1F),
		new Box(9, 0, 50, false, -6F, -1F, -0.5F, 6F, 2F, 1F),
		new Box(10, 0, 0, true, 0F, -7F, 0F, 20F, 20F, 0F),
		new Box(12, 0, 55, true, 0F, -1F, -1F, 12F, 2F, 2F),
		new Box(13, 40, 55, true, -1.5F, -1.5F, -1.5F, 3F, 3F, 3F),
		new Box(14, 0, 30, true, 0F, -1F, -0.5F, 18F, 2F, 1F),
		new Box(15, 0, 34, true, 0F, -1F, -0.5F, 16F, 2F, 1F),
		new Box(16, 0, 38, true, 0F, -1F, -0.5F, 13F, 2F, 1F),
		new Box(17, 0, 42, true, 0F, -1F, -0.5F, 11F, 2F, 1F),
		new Box(18, 0, 46, true, 0F, -1F, -0.5F, 8F, 2F, 1F),
		new Box(19, 0, 50, true, 0F, -1F, -0.5F, 6F, 2F, 1F),
	});

	/** The halo: a ring of eight pieces floating over the head, leaning back a little. */
	static final Shape HALO = new Shape(32, 32, new Part[] {
		new Part(-1, "halo", 0F, -11F, 0F, -0.2F, 0F, 0F),
		new Part(0, "", 0F, 0F, 0F, 0F, 0F, 0F),
		new Part(0, "", 0F, 0F, 0F, 0F, 0.7854F, 0F),
		new Part(0, "", 0F, 0F, 0F, 0F, 1.5708F, 0F),
		new Part(0, "", 0F, 0F, 0F, 0F, 2.35619F, 0F),
		new Part(0, "", 0F, 0F, 0F, 0F, 3.14159F, 0F),
		new Part(0, "", 0F, 0F, 0F, 0F, 3.92699F, 0F),
		new Part(0, "", 0F, 0F, 0F, 0F, 4.71239F, 0F),
		new Part(0, "", 0F, 0F, 0F, 0F, 5.49779F, 0F),
	}, new Box[] {
		new Box(1, 0, 0, false, -2F, -0.5F, -5F, 4F, 1F, 1F),
		new Box(2, 0, 0, false, -2F, -0.5F, -5F, 4F, 1F, 1F),
		new Box(3, 0, 0, false, -2F, -0.5F, -5F, 4F, 1F, 1F),
		new Box(4, 0, 0, false, -2F, -0.5F, -5F, 4F, 1F, 1F),
		new Box(5, 0, 0, false, -2F, -0.5F, -5F, 4F, 1F, 1F),
		new Box(6, 0, 0, false, -2F, -0.5F, -5F, 4F, 1F, 1F),
		new Box(7, 0, 0, false, -2F, -0.5F, -5F, 4F, 1F, 1F),
		new Box(8, 0, 0, false, -2F, -0.5F, -5F, 4F, 1F, 1F),
	});

	/** The dark shades: on the head, drawn {@link DarkShades#SCALE} times bigger. */
	static final Shape DARK_SHADES = shape(DarkShades.PARTS, DarkShades.BOXES);

	/** A 64 × 64 shape from the numbers every version shares. */
	private static Shape shape(final float[][] from, final float[][] cubes) {
		Part[] parts = new Part[from.length];
		for (int i = 0; i < parts.length; i++) {
			float[] p = from[i];
			parts[i] = new Part((int)p[0], "", p[1], p[2], p[3], p[4], p[5], p[6]);
		}
		Box[] boxes = new Box[cubes.length];
		for (int i = 0; i < boxes.length; i++) {
			float[] b = cubes[i];
			boxes[i] = new Box((int)b[0], (int)b[1], (int)b[2], b[3] != 0.0F, b[4], b[5], b[6], b[7], b[8], b[9]);
		}
		return new Shape(64, 64, parts, boxes);
	}

	/** Cloudly, for its picture only: {@link CloudHatLayer} draws the one on the heads. */
	static final Shape CLOUDLY = new Shape(64, 64, new Part[] {
		new Part(-1, "cloud", 0F, 0F, 0F, 0F, 0F, 0F),
	}, new Box[] {
		new Box(0, 0, 0, false, -5F, -12.5F, -4F, 10F, 3F, 8F),
		new Box(0, 0, 12, false, -3F, -15F, -3F, 6F, 3F, 6F),
		new Box(0, 26, 12, false, 0F, -14F, 0.5F, 4F, 2F, 4F),
		new Box(0, 0, 22, false, -7F, -12F, -3F, 3F, 2F, 6F),
		new Box(0, 20, 22, false, 4F, -12F, -2.5F, 3F, 2F, 5F),
	});

	/** This shape with its texture, for a picture of it. */
	static Model model(final Shape shape, final Model.Texture texture) {
		Model model = new Model(texture, shape.textureWidth(), shape.textureHeight());
		for (Box b : shape.boxes()) {
			List<float[]> parts = new ArrayList<>();
			for (int i = b.part(); i >= 0; i = shape.parts()[i].parent()) {
				Part p = shape.parts()[i];
				parts.add(new float[] {p.x(), p.y(), p.z(), p.xRot(), p.yRot(), p.zRot()});
			}
			model.box(b.u(), b.v(), b.mirror(), b.x(), b.y(), b.z(), b.w(), b.h(), b.d(), parts.toArray(new float[0][]));
		}
		return model;
	}

	static Baked bake(final Shape shape) {
		ModelPart[] parts = new ModelPart[shape.parts().length];
		//? if >=1.17 {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition[] made = new PartDefinition[parts.length];
		for (int i = 0; i < parts.length; i++) {
			Part p = shape.parts()[i];
			CubeListBuilder cubes = CubeListBuilder.create();
			for (Box b : shape.boxes()) {
				if (b.part() == i) {
					cubes.texOffs(b.u(), b.v()).mirror(b.mirror()).addBox(b.x(), b.y(), b.z(), b.w(), b.h(), b.d());
				}
			}
			PartDefinition parent = p.parent() < 0 ? mesh.getRoot() : made[p.parent()];
			made[i] = parent.addOrReplaceChild("part" + i, cubes, PartPose.offsetAndRotation(p.x(), p.y(), p.z(), p.xRot(), p.yRot(), p.zRot()));
		}
		ModelPart root = LayerDefinition.create(mesh, shape.textureWidth(), shape.textureHeight()).bakeRoot();
		for (int i = 0; i < parts.length; i++) {
			int parent = shape.parts()[i].parent();
			parts[i] = (parent < 0 ? root : parts[parent]).getChild("part" + i);
		}
		//?} else {
		/*// before 1.17 the parts are made right away, with their texture's size
		ModelPart root = new ModelPart(shape.textureWidth(), shape.textureHeight(), 0, 0);
		for (int i = 0; i < parts.length; i++) {
			Part p = shape.parts()[i];
			ModelPart part = new ModelPart(shape.textureWidth(), shape.textureHeight(), 0, 0);
			part.setPos(p.x(), p.y(), p.z());
			part.xRot = p.xRot();
			part.yRot = p.yRot();
			part.zRot = p.zRot();
			for (Box b : shape.boxes()) {
				if (b.part() == i) {
					part.texOffs(b.u(), b.v());
					part.mirror = b.mirror();
					part.addBox(b.x(), b.y(), b.z(), b.w(), b.h(), b.d());
				}
			}
			(p.parent() < 0 ? root : parts[p.parent()]).addChild(part);
			parts[i] = part;
		}
		*///?}
		return new Baked(shape, root, parts);
	}
}
