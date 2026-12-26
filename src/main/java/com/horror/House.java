package com.horror;

/** Builds the house with vanilla commands. Local coords: x right-to-left, z away from the spawn point. */
final class House {
	static void build(Story s) {
		s.cmd("execute at @a run kill @e[type=!player,distance=..80]");
		s.fill(-14, -1, -3, 14, -1, 34, "grass_block");
		s.fill(-14, 0, -3, 14, 9, 34, "air");
		// shell
		s.fill(-8, -1, 5, 8, -1, 21, "cherry_planks");
		s.fill(-8, 0, 5, 8, 3, 21, "white_concrete");
		s.fill(-7, 0, 6, 7, 3, 20, "air");
		s.fill(-8, 4, 5, 8, 4, 21, "cherry_planks");
		for (int x : new int[]{-8, 8}) for (int z : new int[]{5, 14, 21}) s.fill(x, 0, z, x, 3, z, "stripped_cherry_log");
		s.fill(-6, 1, 5, -4, 2, 5, "pink_stained_glass");
		s.fill(4, 1, 5, 6, 2, 5, "pink_stained_glass");
		// front gate, doorbell, peephole, garden path
		s.door(0, 0, 5, "iron_door", false);
		s.set(2, 1, 4, "stone_button[face=wall,facing=north]");
		s.set(-1, 1, 5, "iron_bars[east=true,west=true]");
		s.fill(-1, -1, 0, 1, -1, 4, "dirt_path");
		for (int x : new int[]{-3, -2, 3, 4}) { s.set(x, 0, 4, x % 2 == 0 ? "pink_tulip" : "allium"); }
		s.set(-2, 1, 4, "air");
		// inner walls
		s.fill(-7, 0, 14, 7, 3, 14, "pink_terracotta");
		s.fill(-2, 0, 15, -2, 3, 20, "pink_terracotta");
		s.fill(3, 0, 15, 3, 3, 20, "pink_terracotta");
		s.fill(-5, 0, 14, -5, 1, 14, "air");
		s.door(0, 0, 14, "cherry_door", false);
		s.door(5, 0, 14, "iron_door", true);
		lights(s, true);
		// 1) drawing room: sofa, rug, TV wall, plants
		s.fill(-7, 0, 8, -6, 0, 11, "barrier");
		prop(s, "sofa", -6.5, 0, 9.5, 270, 1.333);
		prop(s, "tv", 7.44, 1.05, 9.5, 90, 1.47);
		s.fill(-3, 0, 8, 2, 0, 12, "pink_carpet");
		s.fill(8, 1, 8, 8, 2, 11, "black_concrete");
		s.fill(7, 0, 8, 7, 0, 11, "dark_oak_slab");
		s.set(-7, 0, 6, "potted_cherry_sapling"); s.set(7, 0, 6, "bookshelf"); s.set(7, 1, 6, "flower_pot");
		// 2) kitchen
		for (int x : new int[]{-7, -6, -4, -3}) s.set(x, 0, 20, "barrier");
		prop(s, "fridge", -7, 0, 20, 180, 1); prop(s, "stove", -6, 0, 20, 180, 1);
		prop(s, "sink", -4, 0, 20, 180, 1); prop(s, "dishwasher", -3, 0, 20, 180, 1);
		s.set(-7, 0, 17, "crafting_table"); s.set(-7, 0, 16, "barrel"); s.set(-3, 0, 17, "quartz_slab"); s.set(-5, 0, 20, "smoker[facing=north]");
		// 3) toilet room
		s.fill(-1, 0, 20, 0, 0, 20, "barrier"); s.set(2, 0, 20, "barrier");
		prop(s, "bathtub", -0.5, 0, 20, 180, 1); prop(s, "toilet", 2, 0, 20, 180, 1);
		s.set(2, 0, 15, "heavy_weighted_pressure_plate"); s.set(2, 2, 15, "lightning_rod[facing=west]"); s.set(2, 1, 16, "white_stained_glass_pane");
		// 4) bedroom
		s.fill(7, 0, 17, 7, 0, 18, "barrier"); s.fill(4, 0, 17, 4, 1, 17, "barrier"); s.fill(4, 0, 20, 6, 0, 20, "barrier");
		prop(s, "bed", 7, 0, 17.5, 180, 1); prop(s, "wardrobe", 4, 0, 17, 270, 1);
		prop(s, "pc", 5, 0, 20, 180, 1); prop(s, "chair", 5, 0, 19, 0, 1);
		s.set(7, 0, 19, "bookshelf"); s.set(7, 0, 16, "lantern");
		s.set(6, 1, 14, "iron_bars[east=true,west=true]");
		// sugar stall, a very short walk away
		s.fill(-12, -1, 0, -10, -1, 2, "cherry_planks");
		s.fill(-12, 0, 2, -10, 0, 2, "barrel");
		s.fill(-12, 2, 0, -10, 2, 2, "pink_wool");
		for (int x : new int[]{-12, -10}) s.fill(x, 0, 0, x, 1, 0, "cherry_fence");
		s.summon("villager", -11, 0, 1, 270, "NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,CustomName:\"Sugar Uncle\"");
		// TV
		s.summon("text_display", 7.45, 0.55, 9.5, 90,
				"CustomName:\"tv\",background:0,brightness:{sky:15,block:15},text:{text:\"\\uE000\",font:\"horror:tv\"},"
				+ "transformation:{translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],scale:[2.5f,2.5f,2.5f]}");
		s.summon("mannequin", 0, 0, 9, 180,
				"CustomName:\"Mira\",hide_description:1b,immovable:1b,Invulnerable:1b,profile:{texture:\"horror:entity/girl\",model:\"slim\"}");
	}

	/** A custom 3D model standing on height y. */
	static void prop(Story s, String model, double x, double y, double z, int yaw, double width) {
		s.item(model, model, x, y + 0.5, z, yaw, width, 1, 1);
	}

	static void lights(Story s, boolean on) {
		String b = on ? "sea_lantern" : "deepslate_tiles";
		for (int[] p : new int[][]{{-4, 8}, {4, 8}, {-4, 12}, {4, 12}, {-5, 17}, {0, 17}, {5, 17}}) s.set(p[0], 4, p[1], b);
	}
}
