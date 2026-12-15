package com.railrunner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Persistent settings, stored in config/railrunner.json. */
public class RailConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("railrunner.json");

	public int delayTicks = 12;        // ticks between actions (20 ticks = 1 second)
	public int lookahead = 2;          // how many blocks ahead of you the rail goes
	public boolean placeCart = true;   // drop a minecart on placed rails
	public int cartInterval = 5;       // ...every N rails
	public int railType = 0;           // 0 = rail, 1 = powered rail
	public boolean autoSwitch = true;  // switch hotbar slot automatically
	public boolean lockDirection = true; // keep the direction you faced when enabling
	public List<String> servers = new ArrayList<>(); // whitelist of server addresses

	public static final RailConfig INSTANCE = load();

	private static RailConfig load() {
		try {
			if (Files.exists(PATH)) {
				RailConfig c = GSON.fromJson(Files.readString(PATH), RailConfig.class);
				if (c != null) {
					if (c.servers == null) c.servers = new ArrayList<>();
					return c;
				}
			}
		} catch (Exception e) {
			System.err.println("[RailRunner] Could not read config, using defaults: " + e);
		}
		return new RailConfig();
	}

	public void save() {
		try {
			Files.writeString(PATH, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[RailRunner] Could not save config: " + e);
		}
	}
}
