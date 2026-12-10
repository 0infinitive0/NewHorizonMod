package newhorizon.expand.block.defence;

import arc.graphics.Color;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.gen.Building;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

/**
 * A wall that mends itself and the blocks that touch it from its power store. Every {@link #interval} ticks, when it or a neighbour is hurt and the store
 * can pay, it heals itself by {@link #selfPercent} of its health and each touching hurt block by {@link #neighbourPercent} of theirs; a pulse costs
 * {@link #selfCost} for the wall itself and {@link #neighbourCost} for each neighbour. With an empty store it is a plain wall. (It does not mend a touching Regen Wall, which mends itself.)
 */
public class RegenWall extends PowerWall{
	public float interval = 20f;
	public float selfPercent = 0.015f, neighbourPercent = 0.0075f;
	public float selfCost = 60f, neighbourCost = 30f;
	public Color healColor = Color.valueOf("84f491");

	public RegenWall(String name){
		super(name);
		storeColor = healColor;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.repairSpeed, selfPercent * 100f * 60f / interval, StatUnit.percent);
	}

	public class RegenWallBuild extends PowerWallBuild{
		@Override
		public void updateTile(){
			super.updateTile();
			if(Vars.net.client() || !timer(0, interval)) return;
			if(store < 1f) return;
			boolean healed = false;
			if(damaged()){
				float f = spend(selfCost);
				heal(maxHealth * selfPercent * f);
				healed = true;
			}
			for(int i = 0; i < proximity.size; i++){
				Building n = proximity.get(i);
				if(n == null || n.team != team || !n.damaged() || n.block instanceof RegenWall) continue;
				float f = spend(neighbourCost);
				if(f <= 0f) break;
				n.heal(n.maxHealth * neighbourPercent * f);
				Fx.healBlockFull.at(n.x, n.y, n.block.size, healColor, n.block);
				healed = true;
			}
			if(healed) flash = 1f;
		}
	}
}
