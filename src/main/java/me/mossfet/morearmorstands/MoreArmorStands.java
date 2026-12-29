package me.mossfet.morearmorstands;

import me.mossfet.morearmorstands.command.MoreArmorStandsCommand;
import me.mossfet.morearmorstands.config.EditorConfig;
import me.mossfet.morearmorstands.network.ConfigNetworking;
import me.mossfet.morearmorstands.network.PoseEditor;
import me.mossfet.morearmorstands.registry.ModEntityTypes;
import me.mossfet.morearmorstands.registry.ModItems;
import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MoreArmorStands implements ModInitializer {
	public static final String MOD_ID = "morearmorstands";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		ModEntityTypes.initialize(); // Register Entities
		ModItems.initialize();       // Register Items
		MoreArmorStandsCommand.register();
		EditorConfig.register();
		ConfigNetworking.register();
		PoseEditor.register();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
