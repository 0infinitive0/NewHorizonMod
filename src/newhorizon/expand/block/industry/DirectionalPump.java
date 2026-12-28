package newhorizon.expand.block.industry;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.geom.Geometry;
import arc.util.Eachable;
import mindustry.Vars;
import mindustry.entities.units.BuildPlan;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.liquid.LiquidJunction;
import mindustry.world.meta.BlockGroup;
import mindustry.world.meta.Env;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

/**
 * A one-way pump: it takes liquid out of the block behind it and puts it into the block in front, whatever their levels, until the one is empty
 * or the other full. Conduits, by contrast, only level out what they join. It holds nothing itself and takes nothing that is offered to it, so
 * nothing ever goes back through it. It leaves alone a liquid the block behind uses up (a turret's coolant, a factory's input).
 */
public class DirectionalPump extends Block{
	/** The most it moves in a tick. */
	public float pumpSpeed = 10f;
	/** The arrow and the two ports, drawn facing right, and the window the liquid shows through. */
	public TextureRegion topRegion, liquidRegion;

	public DirectionalPump(String name){
		super(name);
		update = true;
		solid = true;
		rotate = true;
		//So that conduits join up to it; it never holds any.
		hasLiquids = true;
		outputsLiquid = true;
		liquidCapacity = 10f;
		group = BlockGroup.liquids;
		envEnabled = Env.any;
	}

	/** A pipe running past the back joins on, since the pump draws from it; past the front or a side it does not. */
	@Override
	public boolean rotatedOutput(int fromX, int fromY, Tile destination){
		Building pump = Vars.world.build(fromX, fromY);
		if(pump == null) return true;
		return destination.x != fromX - Geometry.d4x(pump.rotation) || destination.y != fromY - Geometry.d4y(pump.rotation);
	}

	@Override
	public void load(){
		super.load();
		topRegion = Core.atlas.find(name + "-top");
		liquidRegion = Core.atlas.find(name + "-liquid");
	}

	@Override
	public TextureRegion[] icons(){
		return new TextureRegion[]{region, topRegion};
	}

	@Override
	public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
		Draw.rect(region, plan.drawx(), plan.drawy());
		Draw.rect(topRegion, plan.drawx(), plan.drawy(), plan.rotation * 90f);
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.output, pumpSpeed * 60f, StatUnit.liquidSecond);
	}

	@Override
	public void setBars(){
		super.setBars();
		//There is nothing in it to show.
		removeBar("liquid");
	}

	public class DirectionalPumpBuild extends Building{
		/** What went through last, and how long that still shows. */
		public Liquid moving;
		public float shown;

		@Override
		public void updateTile(){
			shown = Math.max(0f, shown - delta() / 30f);
			if(!enabled) return;
			Building from = behind(), to = front();
			if(from == null || to == null || from.team != team || to.team != team || from.liquids == null) return;
			Liquid current = from.liquids.current();
			if(push(from, to, current)) return;
			//A block with several liquids: try the others.
			from.liquids.each((liquid, amount) -> {
				if(liquid != current && shown < 1f) push(from, to, liquid);
			});
		}

		/** The block behind, looking through any junctions. */
		private Building behind(){
			int back = (rotation + 2) % 4;
			Building from = nearby(back);
			while(from != null && from.block instanceof LiquidJunction) from = from.nearby(back);
			return from;
		}

		private boolean push(Building from, Building to, Liquid liquid){
			float held = from.liquids.get(liquid);
			if(held <= 0.001f || from.block.liquidFilter[liquid.id]) return false;
			Building into = to.getLiquidDestination(this, liquid);
			if(into == null || into == from || into.team != team || into.liquids == null || !into.acceptLiquid(this, liquid)) return false;
			float move = Math.min(Math.min(held, pumpSpeed * delta()), into.block.liquidCapacity - into.liquids.get(liquid));
			if(move <= 0.001f) return false;
			from.liquids.remove(liquid, move);
			into.handleLiquid(this, liquid, move);
			moving = liquid;
			shown = 1f;
			return true;
		}

		@Override
		public boolean acceptLiquid(Building source, Liquid liquid){
			return false;
		}

		@Override
		public void draw(){
			Draw.rect(region, x, y);
			if(moving != null && shown > 0f){
				Draw.color(moving.color, shown);
				Draw.rect(liquidRegion, x, y);
				Draw.color();
			}
			Draw.rect(topRegion, x, y, rotdeg());
		}
	}
}
