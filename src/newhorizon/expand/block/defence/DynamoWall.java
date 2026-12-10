package newhorizon.expand.block.defence;

import arc.graphics.Color;
import mindustry.content.Fx;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

/**
 * A capacitor wall that makes power from the blows it takes: every point of damage that reaches it puts {@link #generateRatio} units of power into
 * its buffer, as far as the buffer will hold. It is a battery, so what it makes feeds the grid when the grid runs short and the walls that touch it
 * (see {@link WallPowerShare}); a wall under fire is a power plant.
 */
public class DynamoWall extends CapacitorWall{
	/** Units of power per point of damage taken. */
	public float generateRatio = 0.8f;

	public DynamoWall(String name){
		super(name);
		chargeColor = Color.valueOf("ffd36b");
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.basePowerGeneration, generateRatio, StatUnit.none);
	}

	public class DynamoWallBuild extends CapacitorWallBuild{
		@Override
		public float handleDamage(float amount){
			if(amount > 0f){
				addPower(amount * generateRatio);
				flash = 1f;
				if(Math.random() < 0.25) Fx.hitLaserBlast.at(x, y, 0f, chargeColor);
			}
			return amount;
		}
	}
}
