package newhorizon.expand.block.defence;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.graphics.Layer;
import mindustry.ui.Bar;
import mindustry.world.blocks.defense.Wall;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

/**
 * A wall that spends power to offset the damage it takes. It keeps a store of {@link #capacity} units of power that it fills from the grid
 * (it only draws power while the store is not full); a hit takes its damage from the store first, {@link #damagePerPower} for every unit, and only
 * what is left reaches the health. With an empty store it is a plain wall. The store belongs to the wall: it is not a battery and gives nothing
 * back to the grid.
 */
public class AegisWall extends Wall{
	public float capacity = 4000f;
	/** Damage that one unit of power takes away. */
	public float damagePerPower = 4f;
	/** Power put into the store each tick at full supply. */
	public float chargeRate = 4f;
	/** The most power that one wall hands to a touching Aegis Wall each tick: the walls in a row level their stores out. */
	public float transferRate = 30f;
	public Color shieldColor = Color.valueOf("7fe0ff");

	public AegisWall(String name){
		super(name);
		hasPower = true;
		update = true;
		flashHit = true;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.shieldHealth, capacity * damagePerPower, StatUnit.none);
		stats.add(Stat.powerCapacity, capacity, StatUnit.powerUnits);
	}

	@Override
	public void setBars(){
		super.setBars();
		addBar("store", (AegisWallBuild b) -> new Bar("stat.powercapacity", shieldColor, () -> b.store / capacity));
	}

	public class AegisWallBuild extends WallBuild{
		/** Power in the store. */
		public float store;
		public float hitFlash;

		/** What the store can still soak up, in damage. */
		public float soak(){
			return store * damagePerPower;
		}

		@Override
		public boolean shouldConsume(){
			return store < capacity;
		}

		@Override
		public float handleDamage(float amount){
			if(amount <= 0f || store <= 0f) return amount;
			float use = Math.min(amount / damagePerPower, store);
			store -= use;
			hitFlash = 1f;
			return amount - use * damagePerPower;
		}

		@Override
		public void updateTile(){
			hitFlash = Math.max(0f, hitFlash - Time.delta / 14f);
			if(store < capacity) store = Math.min(capacity, store + edelta() * chargeRate);
			share();
		}

		/** Hands half of the difference to every touching Aegis Wall that holds less, so power runs along a row of them. */
		public void share(){
			if(store <= 1f) return;
			for(int i = 0; i < proximity.size; i++){
				if(!(proximity.get(i) instanceof AegisWallBuild)) continue;
				AegisWallBuild n = (AegisWallBuild)proximity.get(i);
				float gap = store - n.store;
				if(gap <= 1f) continue;
				float move = Math.min(Math.min(gap / 2f, transferRate * Time.delta), Math.min(store, capacity - n.store));
				if(move <= 0f) continue;
				store -= move;
				n.store += move;
			}
		}

		@Override
		public void draw(){
			super.draw();
			float fill = Mathf.clamp(store / capacity);
			Draw.z(Layer.blockOver);
			if(hitFlash > 0.01f){
				Draw.color(shieldColor, hitFlash * 0.55f);
				Fill.rect(x, y, size * 8f, size * 8f);
			}
			Draw.color(shieldColor, 0.15f + 0.3f * fill);
			Fill.rect(x, y, size * 8f - 6f, size * 8f - 6f);
			Draw.reset();
		}

		@Override
		public void write(arc.util.io.Writes write){
			super.write(write);
			write.f(store);
		}

		@Override
		public void read(arc.util.io.Reads read, byte revision){
			super.read(read, revision);
			store = read.f();
		}
	}
}
