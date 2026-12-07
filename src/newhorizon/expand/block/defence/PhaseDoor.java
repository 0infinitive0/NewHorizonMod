package newhorizon.expand.block.defence;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.entities.Units;
import mindustry.gen.Building;
import mindustry.graphics.Layer;
import mindustry.world.Block;
import mindustry.world.meta.BlockGroup;

import static mindustry.Vars.tilesize;

/**
 * A door that lets its own team through and keeps everyone else out. It is shut, and solid, unless one of its own ground units is next to it and
 * no enemy ground unit is near: an enemy that follows an ally in is still held back. The pathfinder lets the owner's units route through it
 * ({@code teamPassable}) and sends enemies at it to break it.
 */
public class PhaseDoor extends Block{
	/** An ally this near opens the door. */
	public float openRange = 2.2f * tilesize;
	/** An enemy this near keeps it shut. */
	public float guardRange = 2.8f * tilesize;
	public Color glow = Color.valueOf("ff9ff3");
	public TextureRegion openRegion;

	public PhaseDoor(String name){
		super(name);
		//Like a door: not solid by itself, solid while shut (see checkSolid).
		solid = false;
		solidifes = true;
		teamPassable = true;
		update = true;
		group = BlockGroup.walls;
		priority = mindustry.entities.TargetPriority.wall;
		canOverdrive = false;
		emitLight = false;
	}

	@Override
	public void load(){
		super.load();
		openRegion = Core.atlas.find(name + "-open", region);
	}

	@Override
	public TextureRegion[] icons(){
		return new TextureRegion[]{region};
	}

	public class PhaseDoorBuild extends Building{
		public boolean open;
		public float openness;
		protected boolean ally, foe;

		@Override
		public void updateTile(){
			if(timer(0, 6f)){
				ally = false;
				foe = false;
				float r = Math.max(openRange, guardRange) + size * tilesize / 2f;
				Units.nearby(x - r, y - r, r * 2f, r * 2f, u -> {
					if(u.dead() || u.isFlying()) return;
					float d = u.dst(this) - size * tilesize / 2f;
					if(u.team == team){
						if(d <= openRange) ally = true;
					}else if(u.team != mindustry.game.Team.derelict && d <= guardRange){
						foe = true;
					}
				});
				open = ally && !foe;
			}
			openness = Mathf.approachDelta(openness, open ? 1f : 0f, 1f / 12f);
		}

		@Override
		public boolean checkSolid(){
			return !open;
		}

		@Override
		public void draw(){
			Draw.rect(openness > 0.5f ? openRegion : region, x, y);
			Draw.z(Layer.blockOver);
			float a = (0.25f + 0.2f * Mathf.absin(Time.time + id, 30f, 1f)) * (1f - openness * 0.7f);
			Draw.color(glow, a);
			Lines.stroke(1.4f);
			Lines.rect(x - size * 4f + 1.5f, y - size * 4f + 1.5f, size * 8f - 3f, size * 8f - 3f);
			Draw.reset();
		}

		@Override
		public void write(arc.util.io.Writes write){
			super.write(write);
			write.bool(open);
		}

		@Override
		public void read(arc.util.io.Reads read, byte revision){
			super.read(read, revision);
			open = read.bool();
			openness = open ? 1f : 0f;
		}
	}
}
