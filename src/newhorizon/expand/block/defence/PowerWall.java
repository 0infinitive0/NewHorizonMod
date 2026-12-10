package newhorizon.expand.block.defence;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Mathf;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.graphics.Layer;
import mindustry.ui.Bar;
import mindustry.world.blocks.defense.Wall;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

/**
 * A wall with a power store of its own that it spends on what it does (see the walls that extend it). The store fills from the grid, which the wall only
 * draws from while the store is not full ({@code consumePower} is the draw, and so the rate it fills at), and from touching walls that hold power
 * (see {@link WallPowerShare}); it is not a battery and gives nothing back to the grid.
 */
public abstract class PowerWall extends Wall{
	public float capacity = 6000f;
	/** The most power that one wall hands to a touching wall that holds power each tick. */
	public float transferRate = 30f;
	public Color storeColor = Color.valueOf("7fe0ff");

	public PowerWall(String name){
		super(name);
		hasPower = true;
		update = true;
	}

	/** Power the wall takes from the grid into its store each tick, at full supply: what it is set to consume. */
	public float usage(){
		return consPower == null ? 0f : consPower.usage;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.powerCapacity, capacity, StatUnit.powerUnits);
	}

	@Override
	public void setBars(){
		super.setBars();
		addBar("store", (PowerWallBuild b) -> new Bar("stat.powercapacity", storeColor, () -> b.store / capacity));
	}

	public class PowerWallBuild extends WallBuild implements WallPowerShare.Store{
		/** Power in the store. */
		public float store;
		/** Lights up when the wall does what it does. */
		public float flash;

		@Override
		public float stored(){
			return store;
		}

		@Override
		public void stored(float value){
			store = value;
		}

		@Override
		public float capacity(){
			return capacity;
		}

		@Override
		public boolean shouldConsume(){
			return store < capacity;
		}

		/**
		 * Takes up to {@code amount} power from the store and returns how much of what was wanted could be given, from 0 to 1 (a wall that cannot
		 * get all of what it wants does that much less).
		 */
		public float spend(float amount){
			if(amount <= 0f) return 1f;
			float f = Mathf.clamp(store / amount);
			store -= amount * f;
			return f;
		}

		@Override
		public void updateTile(){
			flash = Math.max(0f, flash - Time.delta / 20f);
			if(store < capacity) store = Math.min(capacity, store + edelta() * usage());
			WallPowerShare.share(this, Time.delta, transferRate);
		}

		@Override
		public void draw(){
			super.draw();
			Draw.z(Layer.blockOver);
			float fill = Mathf.clamp(store / capacity);
			Draw.color(storeColor, 0.06f + 0.14f * fill + flash * 0.4f);
			Fill.rect(x, y, size * 8f - 6f, size * 8f - 6f);
			Draw.reset();
		}

		@Override
		public void write(Writes write){
			super.write(write);
			write.f(store);
		}

		@Override
		public void read(Reads read, byte revision){
			super.read(read, revision);
			store = read.f();
		}
	}
}
