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

//? if >=1.17 <1.21.6 {
/*import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.LoggerFactory;

/^*
 * The shader of the interface from 1.17 to 1.21.5. The game's own dropped what is less than a tenth
 * opaque: a glow or a shadow ended in a hard edge. Its files are written here, not in the resources:
 * the first loading screen is drawn before the game has read them.
 *
 * <p>Its "blend" must stay the one of the game's shaders, word for word: the game takes the first it
 * meets as a reference, and sets the others again at each use. With another here, everything the game
 * blends its own way (the dark edges of the screen, the crosshair, the glint) was drawn wrong.
 ^/
final class CanvasShader {
	private static final String FILES = """
		{
			"blend": {"func": "add", "srcrgb": "srcalpha", "dstrgb": "1-srcalpha"},
			"vertex": "misty_canvas",
			"fragment": "misty_canvas",
			"attributes": ["Position", "UV0", "Color"],
			"samplers": [{"name": "Sampler0"}],
			"uniforms": [
				{"name": "ModelViewMat", "type": "matrix4x4", "count": 16, "values": [1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0]},
				{"name": "ProjMat", "type": "matrix4x4", "count": 16, "values": [1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0]},
				{"name": "ColorModulator", "type": "float", "count": 4, "values": [1.0, 1.0, 1.0, 1.0]}
			]
		}
		""";
	private static final String VERTEX = """
		#version 150

		in vec3 Position;
		in vec2 UV0;
		in vec4 Color;

		uniform mat4 ModelViewMat;
		uniform mat4 ProjMat;

		out vec2 texCoord0;
		out vec4 vertexColor;

		void main() {
			gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
			texCoord0 = UV0;
			vertexColor = Color;
		}
		""";
	private static final String FRAGMENT = """
		#version 150

		uniform sampler2D Sampler0;
		uniform vec4 ColorModulator;

		in vec2 texCoord0;
		in vec4 vertexColor;

		out vec4 fragColor;

		void main() {
			fragColor = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
		}
		""";
	private static ShaderInstance shader;
	private static boolean refused;

	private CanvasShader() {
	}

	/^* On the game's thread. The game's own if the graphics card refuses it. ^/
	static ShaderInstance get() {
		if (shader == null && !refused) {
			try {
				//? if >=1.21 {
				shader = new ShaderInstance(CanvasShader::file, "misty_canvas", DefaultVertexFormat.POSITION_TEX_COLOR);
				//?} else {
				/^shader = new ShaderInstance(CanvasShader::file, "misty_canvas", DefaultVertexFormat.POSITION_COLOR_TEX);
				^///?}
			} catch (final IOException | RuntimeException e) {
				refused = true;
				LoggerFactory.getLogger("misty-client").warn("Misty Client: no shader for the interface, the game's instead", e);
			}
		}
		//? if >=1.21 {
		return shader != null ? shader : GameRenderer.getPositionTexColorShader();
		//?} else {
		/^return shader != null ? shader : GameRenderer.getPositionColorTexShader();
		^///?}
	}

	private static ByteArrayInputStream read(final ResourceLocation file) {
		String path = file.getPath();
		return new ByteArrayInputStream((path.endsWith(".json") ? FILES : path.endsWith(".vsh") ? VERTEX : FRAGMENT).getBytes(StandardCharsets.UTF_8));
	}

	//? if >=1.19 {
	private static java.util.Optional<Resource> file(final ResourceLocation file) {
		return java.util.Optional.of(new Resource(net.minecraft.client.Minecraft.getInstance().getVanillaPackResources(), () -> read(file)));
	}
	//?} else {
	/^private static Resource file(final ResourceLocation file) {
		return new net.minecraft.server.packs.resources.SimpleResource("misty", file, read(file), null);
	}
	^///?}
}
*///?}
