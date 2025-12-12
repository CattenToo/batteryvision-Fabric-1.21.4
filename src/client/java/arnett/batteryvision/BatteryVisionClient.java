package arnett.batteryvision;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.autoconfig.serializer.JanksonConfigSerializer;
import me.shedaniel.autoconfig.AutoConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.Iris;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;

import java.awt.*;
import java.text.Format;

@Config(name = "batteryvision")
public class BatteryVisionClient implements ClientModInitializer, ConfigData {
	public static KeyBinding toggleKey;

	public static MutableText displayText = Text.literal("Charge");
	private static MutableText promoText = Text.literal("Developed By ").setStyle(Style.EMPTY.withColor(Formatting.GRAY).withItalic(true))
			.append(Text.literal("New ").setStyle(Style.EMPTY.withBold(true).withItalic(true).withColor(Formatting.RED)))
			.append(Text.literal("Monaco").setStyle(Style.EMPTY.withBold(true).withItalic(true).withColor(Formatting.BLUE)))
			.append(Text.literal(" R&D ").setStyle(Style.EMPTY.withBold(true).withItalic(true).withColor(Formatting.GOLD)));
	private static boolean wasPressed = false;

	@ConfigEntry.Gui.Tooltip

	public static boolean shadersOn = false;
	private static float charge = 100f;

	private static float DRAIN_RATE = 5.0f;
	private static float REGEN_RATE = 1.0f;
	private static float MAX_CHARGE = 100.0f;

	public static final Identifier POWER_OFF_ID = Identifier.of("batteryvision", "power_off");
	public static final SoundEvent POWER_OFF = SoundEvent.of(POWER_OFF_ID);
	public static final Identifier POWER_ON_ID = Identifier.of("batteryvision", "power_on");
	public static final SoundEvent POWER_ON = SoundEvent.of(POWER_ON_ID);
	public static final Identifier SOFT_OFF_ID = Identifier.of("batteryvision", "soft_off");
	public static final SoundEvent SOFT_OFF = SoundEvent.of(SOFT_OFF_ID);



	@Override
	public void onInitializeClient() {

		//adds keybinds
		toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.batteryvision.toggle",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_B,
				"category.batteryvision.controls"
		));

		// Register entity hider
		WorldRenderEvents.BEFORE_ENTITIES.register(this::onBeforeEntities);

		// Add noises
		Registry.register(Registries.SOUND_EVENT, POWER_ON_ID, POWER_ON);
		Registry.register(Registries.SOUND_EVENT, POWER_OFF_ID, POWER_OFF);
		Registry.register(Registries.SOUND_EVENT, SOFT_OFF_ID, SOFT_OFF);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {

			tick();

			Util.getMeasuringTimeNano();
			boolean pressed = BatteryVisionClient.toggleKey.isPressed();

			try
			{
				if(MinecraftClient.getInstance().player.hasStatusEffect(StatusEffects.BLINDNESS) ||
						MinecraftClient.getInstance().player.hasStatusEffect(StatusEffects.DARKNESS))
				{
					if(shadersOn)
						forceShaderOff();
					return;
				}
			}
			catch (Exception e)
			{

			}

			if (pressed && !wasPressed) {
				if(!shadersOn && charge/MAX_CHARGE < .3)
				{
					MinecraftClient.getInstance().getSoundManager().play(
							PositionedSoundInstance.master(SOFT_OFF, 1.0F, .15f));
				}
				else {
					toggleShaders();
				}
			}
			wasPressed = pressed;
		});

		AutoConfig.register(BatteryVisionClient.class, JanksonConfigSerializer::new);

		// HUD overlay using DrawContext + RenderTickCounter
		HudRenderCallback.EVENT.register((DrawContext context, RenderTickCounter tickCounter) -> {
			MinecraftClient client = MinecraftClient.getInstance();
			TextRenderer textRenderer = client.textRenderer;

			VertexConsumerProvider.Immediate immediate = client.getBufferBuilders().getEntityVertexConsumers();

			context.drawText(
					textRenderer,
					displayText,
					context.getScaledWindowWidth() * 11/ 14 - textRenderer.getWidth(displayText) / 2,
					context.getScaledWindowHeight() * 31 / 32 - 12,
					0xFFFFFF,
					true
			);

			context.drawText(
					textRenderer,
					promoText,
					context.getScaledWindowWidth() * 11 / 14 - textRenderer.getWidth(promoText) / 2,
					context.getScaledWindowHeight() * 31 / 32,
					0xFFFFFF,
					true
			);

			immediate.draw(); // flush
		});
	}

	public static void toggleShaders() {
		if (!FabricLoader.getInstance().isModLoaded("iris")) return;

		try {
			if (!shadersOn) {
				// turn on
				Iris.toggleShaders(MinecraftClient.getInstance(), true);

				MinecraftClient.getInstance().getSoundManager().play(
						PositionedSoundInstance.master(POWER_ON, 1.0F, .35f)
				);

			} else {

				// decrease charge to low if above threshold
				if(charge > MAX_CHARGE * 2 / 3)
					charge = MAX_CHARGE / 2;
				else if (charge > MAX_CHARGE / 3)
					charge = MAX_CHARGE / 4;

				// turn off shader
				Iris.toggleShaders(MinecraftClient.getInstance(), false);

				//play the on sound
				MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SOFT_OFF, 1.0F, .15f)
				);
			}

			shadersOn = !shadersOn;

		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static void forceShaderOff()
	{
		//plays shut down sound
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(POWER_OFF, 1.0F, .55f));

		if (!FabricLoader.getInstance().isModLoaded("iris"))
			return;

		try {

			//shaders off
			Iris.toggleShaders(MinecraftClient.getInstance(), false);
			shadersOn = false;

		} catch (Exception e) {
			e.printStackTrace();
		}
	}


	// runs every tick
	public static void tick() {
		if (shadersOn) {

			float drain = DRAIN_RATE * MinecraftClient.getInstance().getRenderTickCounter().getLastFrameDuration();

			//drain limit
			if(Math.abs(drain) > DRAIN_RATE/3)
				drain = 0;

			charge -= drain;

			if (charge <= 0) {
				charge = 0;
				forceShaderOff();
			}
		}
		else if (charge < MAX_CHARGE) {

			float regen = REGEN_RATE * MinecraftClient.getInstance().getRenderTickCounter().getLastFrameDuration();

			//regen multipliers
			if(Math.abs(regen) > REGEN_RATE/3)
				regen = 0;
			else if(charge/MAX_CHARGE > .667)
				regen *= 4;
			else if(charge/MAX_CHARGE > .333)
				regen *= 2;


			charge += regen;

			if (charge > MAX_CHARGE)
				charge = MAX_CHARGE;
		}

		//sick text charge display
		BatteryVisionClient.displayText = Text.literal(String.format("%4d ", (int)charge)).setStyle(Style.EMPTY.withBold(true))
				.append(getChargeBar(charge, MAX_CHARGE, 30))
				.append(String.format(" %4d" ,(int)MAX_CHARGE)).setStyle(Style.EMPTY.withBold(true));
	}

	//Calculates and stylizes the charge bar
	public static MutableText getChargeBar(float charge, float max, int length)
	{
		String out = "";
		int ratio = 0;
		for(int i = length; i >= 1; i--)
		{
			if(charge > (max * i) / (length + 1))
			{
				ratio = i;

				for(; i >= 1; i--)
					out += "#";
			}
			else
				out += "_";
		}

		if(ratio >= length * 2 / 3)
			return Text.literal(out).setStyle(Style.EMPTY.withColor(shadersOn ? Formatting.AQUA : Formatting.BLUE));
		else if(ratio >= length / 3)
			return Text.literal(out).setStyle(Style.EMPTY.withColor(shadersOn ? Formatting.LIGHT_PURPLE : Formatting.GOLD));
		else
			return Text.literal(out).setStyle(Style.EMPTY.withColor(Formatting.RED));

	}

	private void onBeforeEntities(WorldRenderContext context) {

		MinecraftClient client = MinecraftClient.getInstance();

		if (client.world == null)
			return;

		// Hide every other player but client
		client.world.getEntities().forEach(entity -> {
			if (entity instanceof PlayerEntity && entity != client.player) {
				entity.setInvisible(!shadersOn);
			}
		});
	}
}