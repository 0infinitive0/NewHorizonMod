package newhorizon.expand.block.defence;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.graphics.Layer;
import mindustry.world.blocks.defense.Wall;
import mindustry.world.meta.BlockFlag;

/**
 * A wall that is a battery: it keeps a great deal of power ({@code consumePowerBuffered}) which it takes in when the grid has some to spare and gives
 * back when the grid runs short, like any battery, and which it shares with the walls that touch it (see {@link WallPowerShare}). It lights up with its
 * charge.
 */
public class CapacitorWall extends Wall{
	public Color chargeColor = Color.valueOf("7fe0ff");

	public CapacitorWall(String name){
		super(name);
		hasPower = true;
		outputsPower = true;
		consumesPower = true;
		update = true;
		flags = arc.struct.EnumSet.of(BlockFlag.battery);
	}

	public class CapacitorWallBuild extends WallBuild{
		/** Lights up when the wall does something with its power. */
		public float flash;

		/** What is in the buffer now, from 0 to 1. */
		public float charge(){
			return power == null ? 0f : power.status;
		}

		/** Puts {@code amount} power into the buffer, as far as it will go. */
		public void addPower(float amount){
			if(power == null || amount <= 0f) return;
			power.status = Math.min(1f, power.status + amount / block.consPower.capacity);
		}

		@Override
		public void updateTile(){
			flash = Math.max(0f, flash - Time.delta / 20f);
		}

		@Override
		public void draw(){
			super.draw();
			Draw.z(Layer.blockOver);
			Draw.color(chargeColor, 0.06f + 0.2f * Mathf.clamp(charge()) + flash * 0.45f);
			Fill.rect(x, y, size * 8f - 6f, size * 8f - 6f);
			Draw.reset();
		}
	}
}
