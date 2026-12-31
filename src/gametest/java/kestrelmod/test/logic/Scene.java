package kestrelmod.test.logic;

import java.util.List;

/**
 * Commands that build a scene. Positions are relative to the scene's corner, on a stone floor at ~ ~ ~.
 * A scene in which one of the mustHappen things never happens would test nothing, so it fails.
 */
record Scene(String name, int ticks, List<String> commands, List<String> mustHappen) {
	static final int SIZE = 48;

	static List<Scene> all() {
		return List.of(redstone(), wires(), hoppers(), mobs(), village("village", 2000), village("bedtime", 13000), crowd(), solids(), chaos(), blasts(), plants());
	}

	private static Scene redstone() {
		Commands c = new Commands();
		// An observer clock drives a wire, and repeaters pass its pulses on to one device each.
		c.add("fill ~5 ~1 ~5 ~19 ~1 ~5 redstone_wire");
		for (int x : new int[] {6, 8, 10, 12, 14, 16, 18}) c.add("setblock ~" + x + " ~1 ~4 repeater[facing=south]");
		c.add("setblock ~6 ~1 ~3 dispenser[facing=north]{Items:[{Slot:0b,id:arrow,count:64},{Slot:1b,id:snowball,count:16},{Slot:4b,id:egg,count:16}]}");
		c.add("setblock ~8 ~1 ~3 dropper[facing=up]{Items:[{Slot:0b,id:stone,count:64},{Slot:3b,id:dirt,count:64}]}");
		c.add("setblock ~10 ~1 ~3 note_block");
		c.add("setblock ~12 ~1 ~3 iron_door[half=lower]");
		c.add("setblock ~12 ~2 ~3 iron_door[half=upper]");
		c.add("setblock ~14 ~1 ~3 oak_trapdoor[half=bottom]");
		c.add("setblock ~16 ~1 ~3 sticky_piston[facing=up]");
		c.add("setblock ~16 ~2 ~3 slime_block");
		c.add("setblock ~16 ~3 ~3 stone");
		c.add("setblock ~18 ~1 ~3 piston[facing=north]");
		c.add("setblock ~18 ~1 ~2 stone");
		// A large wire field with lamps.
		c.add("setblock ~10 ~1 ~6 repeater[facing=north]");
		c.add("fill ~10 ~1 ~7 ~10 ~1 ~8 redstone_wire");
		c.add("fill ~6 ~1 ~9 ~20 ~1 ~16 redstone_wire");
		c.add("fill ~6 ~0 ~12 ~20 ~0 ~12 redstone_lamp"); // Wire always powers the block below it.
		c.add("setblock ~30 ~1 ~10 chest{Items:[{Slot:0b,id:stone,count:64},{Slot:1b,id:stone,count:64},{Slot:2b,id:stone,count:64},{Slot:3b,id:stone,count:64}]}");
		c.add("setblock ~31 ~1 ~10 comparator[facing=west]");
		c.add("fill ~32 ~1 ~10 ~40 ~1 ~10 redstone_wire");
		c.add("setblock ~30 ~0 ~10 hopper[facing=down]");
		// Repeater ring.
		c.add("fill ~30 ~1 ~20 ~34 ~1 ~24 redstone_wire");
		c.add("fill ~31 ~1 ~21 ~33 ~1 ~23 stone");
		c.add("setblock ~32 ~1 ~20 repeater[facing=west,delay=4]");
		c.add("setblock ~34 ~1 ~22 repeater[facing=north,delay=4]");
		c.add("setblock ~32 ~1 ~24 repeater[facing=east,delay=3]");
		c.add("setblock ~30 ~1 ~22 repeater[facing=south,delay=2]");
		c.add("setblock ~29 ~1 ~20 redstone_block");
		c.add("setblock ~29 ~1 ~20 air");
		c.add("setblock ~3 ~1 ~5 observer[facing=east]");
		c.add("setblock ~4 ~1 ~5 observer[facing=west]");
		return new Scene("redstone", 400, c.list, List.of("contents dispenser", "contents dropper", "block note_block", "block iron_door", "block oak_trapdoor", "block sticky_piston", "block piston", "block moving_piston", "block redstone_lamp", "block repeater", "block redstone_wire", "contents hopper", "contents comparator", "entity arrow"));
	}

	/** Wires that climb, branch and cross chunk borders (at 16 and 32), and parts that react to the order of updates. */
	private static Scene wires() {
		Commands c = new Commands();
		// The clock line runs along the whole scene, boosted by repeaters.
		c.add("fill ~5 ~1 ~5 ~44 ~1 ~5 redstone_wire");
		for (int x = 12; x < 44; x += 10) c.add("setblock ~" + x + " ~1 ~5 repeater[facing=west]");
		// Staircases, up and down again, some under a roof that cuts the wire.
		for (int row = 0; row < 4; row++) {
			int x = 8 + row * 10;
			for (int step = 0; step < 12; step++) {
				int y = 1 + (step < 6 ? step : 11 - step), z = 7 + step;
				if (y > 1) c.add("setblock ~" + x + " ~" + (y - 1) + " ~" + z + " " + (row == 1 ? "glass" : row == 2 ? "stone_slab[type=top]" : "stone"));
				c.add("setblock ~" + x + " ~" + y + " ~" + z + " redstone_wire");
			}
			c.add("setblock ~" + x + " ~1 ~6 repeater[facing=north]");
			if (row == 3) c.add("setblock ~" + x + " ~3 ~8 stone");
			c.add("setblock ~" + x + " ~1 ~19 redstone_lamp");
			// Wire on a powered block, with a torch on its side that switches with it.
			c.add("setblock ~" + (x + 3) + " ~1 ~6 repeater[facing=north]");
			c.add("setblock ~" + (x + 3) + " ~1 ~7 stone");
			c.add("setblock ~" + (x + 3) + " ~2 ~7 redstone_wire");
			c.add("setblock ~" + (x + 3) + " ~1 ~8 redstone_wall_torch[facing=south]");
			c.add("fill ~" + (x + 2) + " ~1 ~9 ~" + (x + 5) + " ~1 ~12 redstone_wire");
			c.add("setblock ~" + (x + 4) + " ~1 ~13 comparator[facing=north,mode=subtract]");
			c.add("fill ~" + (x + 3) + " ~1 ~14 ~" + (x + 5) + " ~1 ~15 redstone_wire");
			// A piston powered through the empty space above it, which it only notices when something next to it updates.
			c.add("setblock ~" + (x + 5) + " ~1 ~17 sticky_piston[facing=south]");
			c.add("setblock ~" + (x + 5) + " ~1 ~16 stone_slab[type=top]");
			c.add("setblock ~" + (x + 5) + " ~2 ~16 redstone_wire[north=side,south=side]");
			c.add("setblock ~" + (x + 5) + " ~1 ~18 stone");
		}
		// Two long lines of equal length that race to a piston, and wires on top of moving blocks.
		c.add("setblock ~5 ~1 ~6 repeater[facing=north]");
		c.add("fill ~5 ~1 ~7 ~5 ~1 ~24 redstone_wire");
		c.add("fill ~5 ~1 ~24 ~30 ~1 ~24 redstone_wire");
		c.add("setblock ~12 ~1 ~24 repeater[facing=west]");
		c.add("setblock ~22 ~1 ~24 repeater[facing=west]");
		c.add("setblock ~5 ~1 ~16 repeater[facing=north]");
		c.add("fill ~30 ~1 ~25 ~30 ~1 ~30 redstone_wire");
		c.add("setblock ~30 ~1 ~31 piston[facing=up]");
		c.add("setblock ~30 ~2 ~31 slime_block");
		c.add("setblock ~31 ~2 ~31 stone");
		c.add("setblock ~31 ~3 ~31 redstone_wire");
		// A bare torch loop that burns out, a trapped chest, a daylight sensor and a target.
		c.add("setblock ~38 ~1 ~30 stone");
		c.add("setblock ~38 ~2 ~30 redstone_torch");
		c.add("setblock ~39 ~1 ~30 redstone_wire");
		c.add("setblock ~39 ~2 ~30 stone");
		c.add("setblock ~39 ~3 ~30 redstone_wire");
		c.add("fill ~37 ~1 ~29 ~37 ~1 ~31 redstone_wire");
		c.add("setblock ~38 ~3 ~30 redstone_wire");
		c.add("setblock ~20 ~1 ~34 target");
		c.add("fill ~18 ~1 ~34 ~19 ~1 ~36 redstone_wire");
		for (int i = 0; i < 6; i++) c.add("summon arrow ~20.5 ~" + (6 + i * 9) + " ~34.5 {Motion:[0d,-0.5d,0d]}");
		c.add("fill ~26 ~1 ~34 ~28 ~1 ~36 redstone_wire");
		c.add("setblock ~27 ~1 ~35 stone_pressure_plate");
		c.add("summon pig ~27.5 ~3 ~35.5 {PersistenceRequired:1b}");
		// A slow clock: four repeaters in a ring. Torches and pistons ignore pulses that are too short.
		c.add("fill ~3 ~1 ~5 ~4 ~1 ~5 redstone_wire");
		c.add("fill ~2 ~1 ~5 ~2 ~1 ~39 redstone_wire");
		for (int z : new int[] {6, 15, 25, 35}) c.add("setblock ~2 ~1 ~" + z + " repeater[facing=south]");
		c.add("fill ~2 ~1 ~40 ~6 ~1 ~44 redstone_wire");
		c.add("fill ~3 ~1 ~41 ~5 ~1 ~43 stone");
		c.add("setblock ~4 ~1 ~40 repeater[facing=west,delay=4]");
		c.add("setblock ~6 ~1 ~42 repeater[facing=north,delay=4]");
		c.add("setblock ~4 ~1 ~44 repeater[facing=east,delay=3]");
		c.add("setblock ~2 ~1 ~42 repeater[facing=south,delay=2]");
		c.add("setblock ~1 ~1 ~40 redstone_block");
		c.add("setblock ~1 ~1 ~40 air");
		return new Scene("wires", 400, c.list, List.of("block redstone_wire", "block repeater", "block redstone_wall_torch", "block redstone_lamp",
				"block comparator", "block sticky_piston", "block piston", "block moving_piston", "block target", "block stone_pressure_plate"));
	}

	private static Scene hoppers() {
		Commands c = new Commands();
		String mixed = "{Items:[{Slot:0b,id:stone,count:64},{Slot:1b,id:oak_planks,count:64},{Slot:2b,id:diamond_sword,count:1},{Slot:3b,id:ender_pearl,count:16},{Slot:4b,id:stone,count:32}]}";
		for (int row = 0; row < 6; row++) {
			int z = 3 + row * 4;
			c.add("setblock ~2 ~2 ~" + z + " chest" + mixed);
			c.add("fill ~2 ~1 ~" + z + " ~20 ~1 ~" + z + " hopper[facing=east]");
			c.add("setblock ~21 ~1 ~" + z + " " + new String[] {"chest", "barrel", "dropper", "trapped_chest", "shulker_box", "hopper[facing=down]"}[row]);
			c.add("setblock ~10 ~1 ~" + (z + 1) + " comparator[facing=north]");
			c.add("fill ~10 ~1 ~" + (z + 2) + " ~14 ~1 ~" + (z + 2) + " redstone_wire");
		}
		// A sorter: the filter only lets sticks through.
		c.add("setblock ~30 ~2 ~5 hopper[facing=down]{Items:[{Slot:0b,id:stick,count:30},{Slot:1b,id:stick,count:1},{Slot:2b,id:feather,count:1},{Slot:3b,id:feather,count:1},{Slot:4b,id:feather,count:1}]}");
		c.add("setblock ~30 ~1 ~5 hopper[facing=down]");
		c.add("setblock ~30 ~3 ~5 chest{Items:[{Slot:0b,id:apple,count:10},{Slot:1b,id:stick,count:50}]}");
		// Furnace fed from above and the side, and a composter.
		c.add("setblock ~35 ~1 ~5 furnace");
		c.add("setblock ~35 ~2 ~5 hopper[facing=down]{Items:[{Slot:0b,id:iron_ore,count:20}]}");
		c.add("setblock ~36 ~1 ~5 hopper[facing=west]{Items:[{Slot:0b,id:coal,count:5}]}");
		c.add("setblock ~38 ~1 ~5 composter");
		c.add("setblock ~38 ~2 ~5 hopper[facing=down]{Items:[{Slot:0b,id:wheat_seeds,count:64}]}");
		// Items lying on hoppers, and minecarts with hoppers and chests.
		c.add("fill ~30 ~1 ~12 ~37 ~1 ~19 hopper[facing=down]");
		for (int i = 0; i < 40; i++) {
			c.add("summon item ~" + (30.5 + i % 8) + " ~" + (3 + i / 8) + " ~" + (12.5 + i % 7) + " {Item:{id:" + (i % 3 == 0 ? "stone" : i % 3 == 1 ? "gold_ingot" : "iron_sword") + ",count:" + (i % 3 == 2 ? 1 : 10 + i) + "}}");
		}
		c.add("fill ~30 ~1 ~30 ~44 ~1 ~30 rail");
		c.add("fill ~35 ~2 ~30 ~38 ~2 ~30 chest" + mixed);
		c.add("summon hopper_minecart ~31.5 ~1.1 ~30.5 {Motion:[0.3d,0d,0d]}");
		c.add("summon chest_minecart ~43.5 ~1.1 ~30.5 {Motion:[-0.3d,0d,0d]}");
		return new Scene("hoppers", 400, c.list, List.of("contents hopper", "contents chest", "contents barrel", "contents dropper", "contents furnace", "contents shulker_box", "block composter", "block comparator", "entity item", "entity hopper_minecart"));
	}

	private static Scene mobs() {
		Commands c = new Commands();
		c.add("fill ~10 ~1 ~10 ~30 ~2 ~10 stone");
		c.add("fill ~20 ~1 ~15 ~20 ~2 ~35 oak_fence");
		c.add("fill ~30 ~0 ~30 ~38 ~0 ~38 water");
		c.add("fill ~12 ~1 ~25 ~16 ~1 ~29 stone_bricks");
		c.add("setblock ~11 ~1 ~27 stone_brick_stairs[facing=east]");
		c.add("fill ~36 ~1 ~8 ~40 ~3 ~8 ladder[facing=south]");
		c.add("fill ~36 ~1 ~7 ~40 ~3 ~7 stone");
		String[] types = {"zombie", "villager", "cow", "wolf", "sheep", "skeleton", "chicken", "spider", "creeper", "pig", "iron_golem", "cat", "zombie", "villager", "rabbit", "husk"};
		for (int i = 0; i < 64; i++) {
			c.add("summon " + types[i % 16] + " ~" + (4.5 + i * 7 % 40) + " ~1 ~" + (4.5 + i * 11 % 41) + " {PersistenceRequired:1b,Rotation:[" + i * 37 % 360 + "f,0f]}");
		}
		return new Scene("mobs", 500, c.list, List.of("entity zombie", "entity villager", "entity skeleton", "entity iron_golem"));
	}

	/** Villagers looking for work, or for a bed. */
	private static Scene village(String name, int time) {
		Commands c = new Commands();
		c.add("time set " + time);
		String[] work = {"composter", "lectern", "smithing_table", "loom", "barrel", "cartography_table", "blast_furnace", "stonecutter"};
		for (int i = 0; i < 16; i++) {
			int x = 4 + i % 4 * 11, z = 4 + i / 4 * 11;
			// A small house with a door, a bed and a workstation.
			c.add("fill ~" + x + " ~1 ~" + z + " ~" + (x + 5) + " ~3 ~" + (z + 5) + " oak_planks hollow");
			c.add("fill ~" + (x + 1) + " ~1 ~" + (z + 1) + " ~" + (x + 4) + " ~2 ~" + (z + 4) + " air");
			c.add("setblock ~" + (x + 2) + " ~1 ~" + (z + 5) + " oak_door[half=lower,facing=north]");
			c.add("setblock ~" + (x + 2) + " ~2 ~" + (z + 5) + " oak_door[half=upper,facing=north]");
			c.add("setblock ~" + (x + 1) + " ~1 ~" + (z + 2) + " red_bed[part=foot,facing=north]");
			c.add("setblock ~" + (x + 1) + " ~1 ~" + (z + 1) + " red_bed[part=head,facing=north]");
			c.add("setblock ~" + (x + 4) + " ~1 ~" + (z + 1) + " " + work[i % 8]);
		}
		c.add("setblock ~21 ~1 ~21 bell");
		c.add("fill ~10 ~0 ~20 ~13 ~0 ~26 farmland[moisture=7]");
		c.add("fill ~10 ~1 ~20 ~13 ~1 ~26 wheat[age=7]");
		c.add("setblock ~12 ~1 ~27 composter");
		for (int i = 0; i < 24; i++) {
			c.add("summon villager ~" + (i % 3 == 0 ? 11.5 : 2.5 + i * 11 % 43) + " ~1 ~" + (i % 3 == 0 ? 28.5 + i / 6 : 21.5 + i % 4) + " {PersistenceRequired:1b,Inventory:[{id:bread,count:12},{id:wheat_seeds,count:16}]"
					+ (i % 3 == 0 ? ",Xp:1,VillagerData:{profession:farmer,level:1,type:plains}}" : "}"));
		}
		// Scares the villagers, so that they change what they do in the middle of a tick.
		if (time < 12000) c.add("summon husk ~40.5 ~1 ~24.5 {PersistenceRequired:1b}");
		return new Scene(name, 700, c.list, List.of("entity villager", "block oak_door", time < 12000 ? "block wheat" : "block red_bed"));
	}

	private static Scene crowd() {
		Commands c = new Commands();
		c.add("fill ~4 ~1 ~4 ~15 ~2 ~15 glass outline");
		for (int i = 0; i < 160; i++) {
			c.add("summon " + (i % 3 == 0 ? "chicken" : i % 3 == 1 ? "cow" : "sheep") + " ~" + (6 + i % 9) + " ~1 ~" + (6 + i / 9 % 9) + " {PersistenceRequired:1b}");
		}
		for (int i = 0; i < 100; i++) {
			c.add("summon item ~" + (25 + i % 10 * 0.6) + " ~" + (1 + i / 50) + " ~" + (6 + i / 10 * 0.6) + " {Item:{id:" + (i % 4 == 0 ? "dirt" : "cobblestone") + ",count:" + (1 + i % 30) + "}}");
			c.add("summon experience_orb ~" + (25 + i % 10 * 0.4) + " ~2 ~" + (26 + i / 10 * 0.4) + " {Value:" + (1 + i % 3) + "s}");
		}
		for (int i = 0; i < 12; i++) c.add("summon " + (i % 2 == 0 ? "oak_boat" : "minecart") + " ~" + (10 + i % 4) + " ~1 ~" + (30 + i / 4));
		return new Scene("crowd", 300, c.list, List.of("entity cow", "entity item", "entity experience_orb", "entity oak_boat", "entity minecart"));
	}

	/** Entities that block others, and blocks with unusual or oversized shapes. Crosses a section border at height 12. */
	private static Scene solids() {
		Commands c = new Commands();
		for (int i = 0; i < 12; i++) {
			c.add("summon " + (i % 3 == 2 ? "oak_chest_boat" : "oak_boat") + " ~" + (6 + i % 4 * 1.2) + " ~" + (1 + i / 4) + " ~" + (6 + i % 3 * 1.3) + " {Rotation:[" + i * 50 + "f,0f]}");
		}
		for (int i = 0; i < 6; i++) c.add("summon shulker ~" + (14 + i % 3 * 2) + ".5 ~1 ~" + (6 + i / 3 * 3) + ".5 {PersistenceRequired:1b,Peek:" + i * 15 + "b}");
		c.add("summon happy_ghast ~24.5 ~10 ~10.5 {PersistenceRequired:1b}");
		String[] shapes = {"oak_fence", "cobblestone_wall", "oak_fence_gate", "oak_stairs", "stone_slab", "snow[layers=5]", "powder_snow", "scaffolding", "lantern", "bamboo", "soul_sand", "honey_block", "slime_block", "cauldron", "hopper", "anvil", "cactus", "pointed_dripstone", "white_carpet", "farmland"};
		for (int i = 0; i < shapes.length; i++) {
			int x = 6 + i % 10 * 3, z = 20 + i / 10 * 4;
			c.add("fill ~" + x + " ~1 ~" + z + " ~" + (x + 1) + " ~1 ~" + (z + 1) + " " + shapes[i]);
			c.add("fill ~" + x + " ~11 ~" + z + " ~" + (x + 1) + " ~11 ~" + (z + 1) + " " + shapes[i]);
		}
		String[] fallers = {"cow", "zombie", "minecart", "item", "chicken", "slime", "oak_boat", "spider", "armor_stand"};
		for (int i = 0; i < 90; i++) {
			String type = fallers[i % 9];
			String data = type.equals("item") ? "Item:{id:stone,count:" + (i + 1) / 2 + "}" : type.equals("slime") ? "Size:" + i % 3 : "PersistenceRequired:1b";
			c.add("summon " + type + " ~" + (5.3 + i * 7 % 300 / 10.0) + " ~" + (3 + i % 13) + " ~" + (i % 3 == 0 ? 6.4 + i % 5 : 19.7 + i % 60 / 10.0) + " {" + data + "}");
		}
		// Pistons moving things that stand on them.
		c.add("setblock ~38 ~1 ~8 sticky_piston[facing=up]");
		c.add("setblock ~38 ~2 ~8 slime_block");
		c.add("setblock ~39 ~2 ~8 stone");
		c.add("setblock ~37 ~2 ~8 stone");
		c.add("fill ~39 ~1 ~11 ~38 ~1 ~11 redstone_wire");
		c.add("setblock ~38 ~1 ~9 repeater[facing=south]");
		c.add("setblock ~38 ~1 ~10 redstone_wire");
		c.add("setblock ~41 ~1 ~11 observer[facing=west]");
		c.add("setblock ~40 ~1 ~11 observer[facing=east]");
		c.add("summon cow ~38.5 ~3 ~8.5 {PersistenceRequired:1b}");
		c.add("summon oak_boat ~39.5 ~3.2 ~8.5");
		return new Scene("solids", 300, c.list, List.of("entity oak_boat", "entity shulker", "entity happy_ghast", "entity slime", "block moving_piston"));
	}

	private static Scene chaos() {
		Commands c = new Commands();
		c.add("fill ~5 ~1 ~5 ~15 ~6 ~15 stone_bricks hollow");
		c.add("fill ~7 ~1 ~7 ~12 ~3 ~12 tnt");
		c.add("fill ~20 ~8 ~5 ~26 ~14 ~11 sand");
		c.add("fill ~28 ~8 ~5 ~32 ~12 ~9 gravel");
		c.add("setblock ~20 ~10 ~25 water");
		c.add("setblock ~24 ~10 ~25 lava");
		c.add("fill ~18 ~4 ~22 ~26 ~4 ~28 oak_slab");
		c.add("fill ~35 ~1 ~20 ~42 ~4 ~27 oak_planks");
		c.add("setblock ~38 ~5 ~23 fire");
		c.add("setblock ~36 ~5 ~21 fire");
		c.add("setblock ~10 ~4 ~10 redstone_block");
		c.add("summon tnt ~40.5 ~8 ~23.5 {fuse:120}");
		c.add("summon creeper ~22.5 ~1 ~36.5 {ignited:1b,powered:1b}");
		c.add("fill ~18 ~1 ~34 ~26 ~2 ~34 glass");
		return new Scene("chaos", 300, c.list, List.of("entity tnt", "entity falling_block", "block water", "block lava", "block sand", "entity item"));
	}

	/** Every kind of explosion, among mobs and mixed blocks, with drops. */
	private static Scene blasts() {
		Commands c = new Commands();
		String[] blocks = {"stone", "dirt", "oak_planks", "obsidian", "glass", "sandstone", "bookshelf", "iron_block"};
		for (int i = 0; i < 36; i++) {
			int x = 4 + i % 6 * 7, z = 4 + i / 6 * 7;
			c.add("fill ~" + x + " ~1 ~" + z + " ~" + (x + 3) + " ~" + (1 + i % 4) + " ~" + (z + 2) + " " + blocks[i * 5 % 8]);
		}
		c.add("fill ~20 ~1 ~8 ~24 ~1 ~10 water");
		c.add("setblock ~12 ~1 ~16 chest{Items:[{Slot:0b,id:diamond,count:20},{Slot:1b,id:stone,count:64}]}");
		c.add("fill ~30 ~1 ~30 ~36 ~1 ~30 rail");
		String[] mobs = {"cow", "zombie", "sheep", "villager", "chicken", "armor_stand", "pig", "iron_golem"};
		for (int i = 0; i < 40; i++) c.add("summon " + mobs[i % 8] + " ~" + (3.5 + i * 11 % 41) + " ~6 ~" + (3.5 + i * 17 % 41) + " {PersistenceRequired:1b}");
		for (int i = 0; i < 40; i++) c.add("summon tnt ~" + (5.5 + i * 13 % 37) + " ~" + (6 + i % 3) + " ~" + (5.5 + i * 7 % 37) + " {fuse:" + (20 + i * 5) + "}");
		for (int i = 0; i < 6; i++) {
			c.add("summon creeper ~" + (8.5 + i * 6) + " ~6 ~" + (38.5 - i * 5) + " {ignited:1b,Fuse:" + (30 + i * 15) + "s,powered:" + i % 2 + "b}");
			c.add("summon wither_skull ~" + (10.3 + i * 5) + " ~12 ~" + (9.7 + i * 5) + " {dangerous:" + i % 2 + "b,Motion:[0.05d,-0.4d,0.02d],acceleration_power:0.05d}");
			c.add("summon fireball ~" + (7.3 + i * 6) + " ~14 ~" + (30.2 - i * 3) + " {ExplosionPower:" + (1 + i % 3) + "b,Motion:[0.02d,-0.4d,0.05d],acceleration_power:0.05d}");
			c.add("summon wind_charge ~" + (9.3 + i * 5) + " ~10 ~" + (20.2 + i * 2) + " {Motion:[0d,-0.3d,0d]}");
		}
		c.add("summon tnt_minecart ~31.5 ~1.1 ~30.5 {fuse:90}");
		c.add("summon tnt_minecart ~34.5 ~1.1 ~30.5 {fuse:140}");
		c.add("summon end_crystal ~24.5 ~8 ~24.5");
		c.add("summon arrow ~24.5 ~14 ~24.5 {Motion:[0d,-1d,0d]}");
		return new Scene("blasts", 260, c.list, List.of("block air", "block fire", "entity item", "entity tnt", "entity creeper", "entity wither_skull", "entity fireball", "entity wind_charge", "entity tnt_minecart", "entity end_crystal"));
	}

	private static Scene plants() {
		Commands c = new Commands();
		c.add("gamerule random_tick_speed 300");
		c.add("fill ~2 ~5 ~2 ~45 ~5 ~45 glowstone");
		c.add("fill ~3 ~0 ~3 ~12 ~0 ~12 farmland[moisture=7]");
		c.add("setblock ~7 ~0 ~7 water");
		c.add("fill ~3 ~1 ~3 ~12 ~1 ~6 wheat");
		c.add("fill ~3 ~1 ~8 ~12 ~1 ~9 carrots");
		c.add("fill ~3 ~1 ~11 ~12 ~1 ~11 pumpkin_stem");
		c.add("fill ~16 ~0 ~3 ~30 ~0 ~14 grass_block");
		c.add("fill ~20 ~0 ~6 ~28 ~0 ~12 dirt");
		c.add("fill ~16 ~0 ~20 ~22 ~0 ~20 sand");
		c.add("fill ~16 ~0 ~21 ~22 ~0 ~21 water");
		c.add("fill ~16 ~1 ~20 ~22 ~1 ~20 sugar_cane");
		c.add("fill ~30 ~0 ~20 ~34 ~0 ~24 sand");
		c.add("setblock ~31 ~1 ~21 cactus");
		c.add("setblock ~33 ~1 ~23 cactus");
		c.add("fill ~5 ~2 ~30 ~12 ~3 ~36 oak_leaves[distance=7]");
		c.add("fill ~20 ~0 ~30 ~24 ~0 ~34 mycelium");
		c.add("setblock ~22 ~1 ~32 brown_mushroom");
		c.add("fill ~30 ~1 ~34 ~36 ~1 ~36 copper_block");
		c.add("fill ~30 ~1 ~40 ~36 ~1 ~42 ice");
		return new Scene("plants", 300, c.list, List.of("block wheat", "block carrots", "block sugar_cane", "block cactus", "block grass_block", "block pumpkin_stem"));
	}

	private static final class Commands {
		private final java.util.ArrayList<String> list = new java.util.ArrayList<>();

		void add(String command) {
			list.add(command);
		}
	}
}
