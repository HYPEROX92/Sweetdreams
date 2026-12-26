package com.horror;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

final class Story {
	enum Stage { ARRIVE, BELL, BUSY, SHOP, BUY, DELIVER, EAT, PEEK, SEARCH, KEY, ESCAPE, END }
	private record Task(long at, Runnable run) {}
	private record Step(double x, double z, int wait) {}

	private final MinecraftServer server;
	private final ServerPlayer player;
	private final BlockPos o;
	private final List<Task> tasks = new ArrayList<>();
	private final List<Step> path = new ArrayList<>();
	private Runnable arrived;
	private Stage stage = Stage.ARRIVE;
	private long now, clock;
	private double gx, gz = 9;
	private int money = 50, bites, waiting;
	private boolean hidden, checking, hasKey;
	private double hx, hz;

	Story(MinecraftServer server, ServerPlayer player) {
		this.server = server;
		this.player = player;
		this.o = new BlockPos(0, player.blockPosition().getY(), 0); // fixed spot, so rejoining never shifts the house
	}

	// ---------- helpers ----------
	void cmd(String c) { server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), c); }
	private String at(double x, double y, double z) {
		return String.format(Locale.ROOT, "%.2f %.2f %.2f", o.getX() + 0.5 + x, o.getY() + y, o.getZ() + 0.5 + z);
	}
	private String block(int x, int y, int z) { return (o.getX() + x) + " " + (o.getY() + y) + " " + (o.getZ() + z); }
	void set(int x, int y, int z, String b) { cmd("setblock " + block(x, y, z) + " " + b + " strict"); }
	void fill(int x1, int y1, int z1, int x2, int y2, int z2, String b) { cmd("fill " + block(x1, y1, z1) + " " + block(x2, y2, z2) + " " + b); }
	void door(int x, int y, int z, String type, boolean open) { door(x, y, z, type, open, "south"); }
	private void door(int x, int y, int z, String type, boolean open, String facing) {
		String s = type + "[facing=" + facing + ",open=" + open + ",half=";
		set(x, y, z, s + "lower]");
		set(x, y + 1, z, s + "upper]");
	}
	void summon(String type, double x, double y, double z, int yaw, String nbt) {
		cmd("summon " + type + " " + at(x, y, z) + " {Rotation:[" + yaw + "f,0f]," + nbt + "}");
	}
	void after(int ticks, Runnable r) { tasks.add(new Task(now + ticks, r)); }
	private void fx(String kind, String a, String b) { ServerPlayNetworking.send(player, new Fx(kind, a, b)); }
	private void sound(String name) { cmd("execute at @a run playsound horror:" + name + " master @a ~ ~ ~ 1"); }
	private void objective(String text) { fx("objective", text, ""); }
	private String me() { return player.getName().getString(); }
	/** Queues a subtitle and returns the time at which the next line may start. */
	private int say(int t, String who, String text) {
		after(t, () -> {
			fx("say", who, text);
			if (who.equals("Mira")) { sound("voice_girl"); swing(); }
			if (who.equals("Devil")) sound("voice_devil");
		});
		return t + 40 + text.length();
	}
	private void swing() {
		for (Entity e : player.level().getAllEntities())
			if (e instanceof LivingEntity l && e.getName().getString().equals("Mira")) l.swing(InteractionHand.MAIN_HAND, true);
	}

	// ---------- girl animation ----------
	private void girl(double x, double z, float yaw, float pitch) {
		gx = x; gz = z;
		cmd("tp @e[name=Mira,limit=1] " + at(x, 0, z) + " " + yaw + " " + pitch);
	}
	private void pose(String p) { cmd("data merge entity @e[name=Mira,limit=1] {pose:\"" + p + "\"}"); }
	private void skin(String s) { cmd("data merge entity @e[name=Mira,limit=1] {profile:{texture:\"horror:entity/" + s + "\",model:\"slim\"}}"); }
	private void walk(Runnable done, Step... steps) { path.clear(); path.addAll(List.of(steps)); waiting = 0; arrived = done; }
	private static Step to(double x, double z) { return new Step(x, z, 0); }
	private void moveGirl() {
		if (arrived == null) return;
		if (waiting > 0) {
			float look = (float) Math.sin(now / 9.0) * 55;
			girl(gx, gz, look + (gx < -4 ? 90 : 0), 10);
			if (--waiting > 0) return;
		}
		if (path.isEmpty()) { Runnable r = arrived; arrived = null; r.run(); return; }
		Step s = path.get(0);
		double dx = s.x - gx, dz = s.z - gz, d = Math.hypot(dx, dz), v = 0.13;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		if (d <= v) { girl(s.x, s.z, yaw, 0); waiting = s.wait; path.remove(0); }
		else girl(gx + dx / d * v, gz + dz / d * v, yaw, 0);
		if (now % 8 == 0) cmd("playsound minecraft:block.wood.step master @a " + at(gx, 0, gz) + " 0.7");
	}

	// ---------- chapter ----------
	void start() {
		tasks.clear(); path.clear(); arrived = null; hidden = false; hasKey = false; money = 50; bites = 0; gx = 0; gz = 9;
		stage = Stage.ARRIVE;
		for (String r : new String[]{"advance_time false", "advance_weather false", "spawn_mobs false", "send_command_feedback false"}) cmd("gamerule " + r);
		cmd("gamemode adventure @a"); cmd("clear @a"); cmd("effect clear @a");
		cmd("time set noon"); cmd("weather clear");
		cmd("tp @a " + at(0, 0, 0) + " 0 0");
		fx("cine", "black", ""); fx("wallet", "50", "");
		after(40, () -> { // wait for the chunks
			House.build(this);
			fx("cine", "off", ""); sound("hum");
			objective("Peek through the little window, then ring the bell");
		});
	}

	boolean useBlock(BlockPos p) {
		int x = p.getX() - o.getX(), y = p.getY() - o.getY(), z = p.getZ() - o.getZ();
		if (stage == Stage.ARRIVE && x == 2 && z == 4) ringBell();
		else if (stage == Stage.EAT && x <= -5 && z >= 7 && z <= 12) objective("Eat first!");
		else if (stage == Stage.SEARCH && x <= -5 && z >= 7 && z <= 12) hide();
		else if (stage == Stage.KEY && x == 4 && z == 20) takeKey();
		else if ((stage == Stage.SEARCH || stage == Stage.KEY || stage == Stage.ESCAPE) && x == 0 && z == 5) tryGate();
		return !(x == 0 && z == 14); // only the toilet door behaves normally
	}

	void useEntity(String name) {
		if (name.equals("Sugar Uncle") && stage == Stage.BUY) fx("shop", String.valueOf(money), "");
		else if (name.equals("Mira") && stage == Stage.DELIVER && player.getMainHandItem().is(Items.SUGAR)) deliver();
		else if (name.equals("Food") && stage == Stage.EAT) bite();
	}

	void choice(String action) {
		if (action.equals("buy") && stage == Stage.BUY && money >= 20) {
			money -= 20; stage = Stage.DELIVER;
			fx("wallet", String.valueOf(money), "");
			cmd("item replace entity @a weapon.mainhand with minecraft:sugar[item_model=\"horror:sugar_pack\",item_name=\"Golden Cane Sugar 1kg\"]");
			sound("coin");
			objective("Bring the sugar to Mira (right-click her)");
		}
		if (action.equals("replay") && stage == Stage.END) start();
	}

	private void ringBell() {
		stage = Stage.BELL;
		sound("bell");
		int t = say(30, "Mira", "Wait, I'm coming!");
		after(t, () -> walk(() -> {
			door(0, 0, 5, "iron_door", true);
			cmd("playsound minecraft:block.iron_door.open master @a " + at(0, 1, 5));
			girl(0, 6, 180, 0);
			greet();
		}, to(0, 6.3)));
	}

	private void greet() {
		stage = Stage.BUSY;
		int t = say(10, "Mira", "Hey! How can I help you?");
		t = say(t, me(), "I need a place to stay tonight. I'm really hungry.");
		after(t, () -> { sound("hmm"); fx("say", "Mira", "Hmmm..."); });
		for (int i = 0; i < 100; i += 2) {
			int k = i;
			after(t + k, () -> girl(0, 6, 180 + (float) Math.sin(k / 16.0) * 25, -18 + (float) Math.sin(k / 8.0) * 8));
		}
		t = say(t + 100, "Mira", "I can let you stay, but only if you buy me some sugar.");
		after(t - 40, () -> girl(0, 6, 180, 0));
		t = say(t, me(), "Okay, deal! Where is the shop?");
		t = say(t, "Mira", "Right by the gate, at " + block(-11, 0, 1) + ". Look for the pink roof!");
		after(t, () -> { stage = Stage.BUY; objective("Buy sugar at " + block(-11, 0, 1) + " (right-click the seller)"); });
	}

	private void deliver() {
		stage = Stage.BUSY;
		cmd("clear @a minecraft:sugar");
		door(0, 0, 5, "iron_door", false);
		cmd("item replace entity @e[name=Mira,limit=1] weapon.mainhand with minecraft:sugar[item_model=\"horror:sugar_pack\"]");
		int t = say(5, "Mira", "Oh, thanks! Go sit in the drawing room.");
		after(t, () -> {
			sound("tv"); objective("Relax and watch TV");
			walk(() -> {
				girl(-5, 19, 0, 25);
				for (int i = 0; i < 300; i += 40) after(i, () -> { swing(); cmd("playsound minecraft:block.furnace.fire_crackle master @a " + at(-6, 1, 20)); cmd("particle smoke " + at(-6, 1.2, 20) + " 0.2 0.2 0.2 0.01 8"); });
				after(360, this::serveFood);
			}, to(0, 12.5), to(-5, 13), to(-5, 15), to(-5, 19));
		});
	}

	private void serveFood() {
		cmd("item replace entity @e[name=Mira,limit=1] weapon.mainhand with minecraft:bread");
		walk(() -> {
			cmd("item replace entity @e[name=Mira,limit=1] weapon.mainhand with minecraft:air");
			set(-4, 0, 10, "cherry_slab[type=top]");
			// burger: 4 layers, pizza: 4 slices. Each right-click removes one piece.
			String[] burger = {"orange_terracotta", "brown_concrete", "yellow_concrete", "orange_terracotta"};
			for (int i = 0; i < 4; i++) piece("b" + i, burger[i], -4.25, 1.0 + i * 0.09, 9.65, 0.35f, 0.09f);
			for (int i = 0; i < 4; i++) piece("p" + i, "honeycomb_block", -4.3 + (i % 2) * 0.24, 1.0, 10.1 + (i / 2) * 0.24, 0.22f, 0.05f);
			summon("interaction", -4, 1, 10, 0, "CustomName:\"Food\",width:1.1f,height:0.6f");
			bites = 0; stage = Stage.EAT;
			say(0, "Mira", "Cheeseburger and pizza! Eat while it's hot.");
			objective("Right-click the food to eat it, bite by bite");
		}, to(-5, 15), to(-5, 13), to(-3, 11));
	}

	private void piece(String name, String block, double x, double y, double z, float w, float h) {
		summon("block_display", x, y, z, 0, "CustomName:\"" + name + "\",block_state:{Name:\"minecraft:" + block + "\"},transformation:{translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],scale:[" + w + "f," + h + "f," + w + "f]}");
	}

	private void bite() {
		if (bites >= 8) return;
		cmd("kill @e[name=" + (bites < 4 ? "b" + (3 - bites) : "p" + (bites - 4)) + "]");
		cmd("playsound minecraft:entity.generic.eat master @a " + at(-4, 1, 10));
		cmd("particle minecraft:happy_villager " + at(-4, 1.4, 10) + " 0.2 0.2 0.2 0 4");
		if (++bites == 8) { stage = Stage.BUSY; cmd("kill @e[name=Food]"); bedtime(); }
	}

	private void bedtime() {
		walk(() -> {
			girl(-4.8, 9.5, 90, 20);
			int t = say(0, "Mira", "There's only one bedroom, so sleep on the sofa. Like this.");
			after(20, () -> pose("crouching"));
			after(70, () -> pose("standing"));
			after(t, () -> {
				set(-7, 0, 8, "white_wool"); set(-6, 1, 9, "pink_carpet"); set(-6, 1, 10, "pink_carpet");
				sound("cloth");
			});
			t = say(t + 20, "Mira", "Here's your pillow and blanket.");
			after(t, () -> { House.lights(this, false); cmd("time set midnight"); sound("click"); });
			t = say(t + 10, "Mira", "Sweet dreams...");
			after(t, () -> walk(() -> { door(5, 0, 14, "iron_door", false); fallAsleep(); }, to(0, 12.5), to(5, 13), to(5, 18)));
		}, to(-4.8, 9.5));
	}

	private void fallAsleep() {
		cmd("tp @a " + at(-6, 0.6, 9.5) + " -90 -30");
		fx("cine", "sleep", ""); objective("");
		after(160, () -> {
			cmd("weather thunder"); sound("thunder"); sound("death"); fx("cine", "flash", "");
			say(40, me(), "What was that?! ...Mira?");
			after(60, () -> { stage = Stage.PEEK; girl(5, 18, 0, 25); pose("crouching"); summonDevil(); objective("Check on Mira. Look through the hole by her door"); });
		});
	}

	private void summonDevil() {
		summon("mannequin", 5, 0, 19.3, 180, "CustomName:\"Devil\",hide_description:1b,immovable:1b,profile:{texture:\"horror:entity/devil\",model:\"wide\"}");
	}

	private void ritual() {
		stage = Stage.BUSY; objective("Stay quiet... and listen");
		for (int i = 0; i < 700; i += 10) after(i, () -> cmd("particle minecraft:soul_fire_flame " + at(5, 0.2, 18.6) + " 0.7 0.1 0.7 0.01 12"));
		sound("drone");
		int t = say(10, "Mira", "I will do anything to bring back my daughter.");
		after(t, () -> flashback(() -> {
			int u = say(10, "Devil", "Anything? Then I want " + me() + "'s head.");
			u = say(u, "Mira", "No... take mine. That child only asked me for a bed.");
			u = say(u, "Devil", "Your soul is grief and salt. It is worth nothing to me.");
			u = say(u, "Mira", "They ate at my table. They bought me sugar. Please.");
			u = say(u, "Devil", "Lily loved sugar too. Do you still remember her laugh?");
			u = say(u + 30, "Mira", "...Every night.");
			u = say(u, "Devil", "One stranger. One head. And she wakes before sunrise.");
			u = say(u + 30, "Mira", "Forgive me, " + me() + ". I want my daughter back.");
			after(u, this::hunt);
		}));
	}

	private void flashback(Runnable then) {
		fx("cine", "memory", "A memory... one year ago");
		set(0, 0, 30, "stonecutter[facing=east]");
		summon("mannequin", -4, 0, 30, 270, "CustomName:\"Mum\",hide_description:1b,profile:{texture:\"horror:entity/girl\",model:\"slim\"}");
		summon("mannequin", -3, 0, 30, 270, "CustomName:\"Lily\",hide_description:1b,profile:{texture:\"horror:entity/girl\",model:\"slim\"},attributes:[{id:\"minecraft:scale\",base:0.6d}]");
		cmd("tp @a " + at(-1, 0, 24.5) + " 0 8");
		cmd("effect give @a minecraft:slowness infinite 255 true");
		for (int i = 0; i < 90; i += 2) {
			double x = -4 + i * 0.04;
			after(20 + i, () -> {
				cmd("tp @e[name=Mum] " + at(x, 0, 30) + " 270 0");
				cmd("tp @e[name=Lily] " + at(x + 0.9, 0, 30) + " 270 0");
			});
		}
		say(30, "Lily", "Mummy, look! I can balance!");
		after(110, () -> cmd("tp @e[name=Lily] " + at(0, 0.6, 30) + " 270 60"));
		// the moment itself is never shown: hard cut to black
		after(116, () -> { fx("cine", "black", ""); sound("slice"); cmd("kill @e[name=Lily]"); cmd("kill @e[name=Mum]"); });
		say(130, "Mira", "LILY!!!");
		after(200, () -> {
			set(0, 0, 30, "air"); cmd("effect clear @a minecraft:slowness");
			cmd("tp @a " + at(6, 0, 12.5) + " 0 10");
			fx("cine", "off", ""); then.run();
		});
	}

	private void hunt() {
		stage = Stage.SEARCH; skin("girl_angry"); pose("standing");
		cmd("kill @e[name=Devil]");
		cmd("item replace entity @e[name=Mira,limit=1] weapon.mainhand with minecraft:iron_sword[item_name=\"Sharp Knife\"]");
		sound("sting");
		fx("say", "Narrator", "She is taking the knife. RUN!");
		objective("Try the gate. Then HIDE: right-click the sofa and HOLD SHIFT");
		after(240, () -> {
			door(5, 0, 14, "iron_door", true); sound("creak");
			say(0, "Mira", "Where are you, sweetie...?");
			walk(this::inspect, to(5, 13), to(-5, 13), new Step(-5, 17, 60), to(-5, 13), new Step(0, 13, 30),
					new Step(0, 16, 60), to(0, 13), new Step(3, 9, 50), to(-4.3, 9.5));
		});
	}

	private void tryGate() {
		if (stage == Stage.ESCAPE) {
			door(0, 0, 5, "iron_door", true); sound("creak"); objective("GET OUT!");
		} else { sound("locked"); fx("say", me(), "Locked! I need a key..."); }
	}

	private void hide() {
		if (hidden) return;
		hidden = true; hx = -6; hz = 9.5;
		cmd("tp @a " + at(hx, 0.5, hz) + " -90 25");
		cmd("effect give @a minecraft:invisibility infinite 0 true");
		fx("cine", "hide", ""); objective("Hold SHIFT. Don't move!");
	}

	private void inspect() {
		if (!hidden) { caught(); return; }
		checking = true; girl(-4.3, 9.5, 90, 35); sound("heartbeat");
		say(0, "Mira", "I can smell the burger on you...");
		after(120, () -> {
			if (stage != Stage.SEARCH || !checking) return;
			checking = false;
			say(0, "Mira", "Hm. Not here.");
			walk(() -> {
				stage = Stage.KEY; hidden = false;
				door(0, 0, 14, "cherry_door", false);
				cmd("effect clear @a minecraft:invisibility"); fx("cine", "off", "");
				objective("She's in the toilet. Search the drawer at her gaming desk!");
			}, to(-3, 13), to(0, 13), to(0, 17));
		});
	}

	private void takeKey() {
		if (hasKey) return;
		hasKey = true; sound("drawer");
		summon("block_display", 3.65, 0.35, 19.6, 0, "CustomName:\"drawer\",teleport_duration:15,block_state:{Name:\"minecraft:spruce_trapdoor\"},transformation:{translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],scale:[0.7f,1f,0.6f]}");
		after(5, () -> cmd("tp @e[name=drawer] " + at(3.65, 0.35, 19.0)));
		after(30, () -> {
			cmd("item replace entity @a weapon.mainhand with minecraft:tripwire_hook[item_name=\"Gate Key\"]");
			stage = Stage.ESCAPE;
			objective("Unlock the gate and escape!");
		});
	}

	private void caught() {
		stage = Stage.BUSY; checking = false; path.clear(); arrived = null;
		sound("death"); fx("cine", "caught", "SHE FOUND YOU");
		after(80, this::start);
	}

	private void escape() {
		stage = Stage.END; path.clear(); arrived = null;
		door(0, 0, 5, "iron_door", true);
		girl(0, 5.4, 180, 0);
		cmd("tp @a " + at(0, 0, -1) + " 0 -3");
		cmd("effect give @a minecraft:slowness infinite 255 true");
		fx("cine", "movie", ""); objective(""); sound("huff");
		int t = say(30, me(), "*huff*... huff...");
		t = say(t, "Mira", "I will catch you later.");
		after(t, () -> sound("laugh"));
		for (int i = 0; i < 60; i += 4) { int k = i; after(t + i, () -> girl(0, 5.4, 180, k % 8 == 0 ? -20 : 5)); }
		after(t + 80, () -> { fx("cine", "title", "END OF CHAPTER 1"); sound("sting"); });
		after(t + 180, () -> fx("end", "", ""));
	}

	void tick() {
		now++;
		for (Task task : List.copyOf(tasks)) if (task.at <= now && tasks.remove(task)) task.run.run();
		moveGirl();
		if (stage != Stage.ARRIVE && stage != Stage.END && now % 20 == 0) cmd("effect give @a minecraft:saturation 2 0 true");
		if (now % 8 == 0) cmd("data merge entity @e[name=tv,limit=1] {text:{text:\"" + (char) ('\uE000' + (clock++ % 24)) + "\",font:\"horror:tv\"}}");
		double x = player.getX() - o.getX() - 0.5, z = player.getZ() - o.getZ() - 0.5;
		if (stage == Stage.PEEK && z > 11.5 && x > 4.5 && x < 7.5) ritual();
		if (stage == Stage.SEARCH && checking && (!player.isShiftKeyDown() || Math.hypot(x - hx, z - hz) > 0.4)) caught();
		if (stage == Stage.SEARCH && !hidden && arrived != null && Math.hypot(x - gx, z - gz) < 1.8) caught();
		if (stage == Stage.ESCAPE && z < 3.5) escape();
	}
}
