package newhorizon.expand.block.defence;

import mindustry.world.blocks.defense.Wall;

/**
 * A wall that loses at most 1 health to any hit, however hard: a hit of any size costs exactly 1, and a tiny one (a tick of fire, a beam's tick)
 * costs its own small amount. {@code handleDamage} is the one place every damage call of a building ends in, so bullets, splash, lasers and the
 * pierce versions all pass through it.
 */
public class OneHitWall extends Wall{
	public OneHitWall(String name){
		super(name);
	}

	public class OneHitWallBuild extends WallBuild{
		@Override
		public float handleDamage(float amount){
			return Math.min(amount, 1f);
		}
	}
}
