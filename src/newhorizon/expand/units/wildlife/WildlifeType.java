package newhorizon.expand.units.wildlife;

import arc.math.Mathf;
import arc.struct.Seq;
import mindustry.content.Items;
import mindustry.type.Item;
import mindustry.type.ItemStack;
import newhorizon.expand.units.unitType.NHUnitType;

/**
 * A wild animal: harmless, grazes in herds, runs from gunfire and leaves loot when it is killed. The loot is a set of independent rolls
 * ({@link #drop}); if every roll misses a kill still drops silicon, so it is never empty.
 */
public class WildlifeType extends NHUnitType{
	public static class Drop{
		public final Item item;
		public final float chance;
		public final int min, max;

		public Drop(Item item, float chance, int min, int max){
			this.item = item;
			this.chance = chance;
			this.min = min;
			this.max = max;
		}
	}

	/** Where an animal lives: on the ground, on the water, or in the air. Each habitat has its own cap and its own spawn rule. */
	public enum Habitat{
		land, water, air
	}

	public final Seq<Drop> loot = new Seq<>();
	public Habitat habitat = Habitat.land;
	/** How likely this species is to be picked for a new herd, relative to the others. */
	public float weight = 1f;
	/** How many animals a herd has when it spawns (both ends included). */
	public int herdMin = 1, herdMax = 1;

	public WildlifeType(String name){
		super(name);
	}

	public WildlifeType drop(Item item, float chance, int min, int max){
		loot.add(new Drop(item, chance, min, max));
		return this;
	}

	/** One kill's loot: each drop is rolled on its own, and at least some silicon always comes out. */
	public Seq<ItemStack> rollLoot(){
		Seq<ItemStack> out = new Seq<>();
		for(Drop d : loot){
			if(Mathf.chance(d.chance)) out.add(new ItemStack(d.item, Mathf.random(d.min, d.max)));
		}
		if(out.isEmpty()){
			int silicon = 1;
			for(Drop d : loot){
				if(d.item == Items.silicon) silicon = Math.max(1, d.min);
			}
			out.add(new ItemStack(Items.silicon, silicon));
		}
		return out;
	}
}
