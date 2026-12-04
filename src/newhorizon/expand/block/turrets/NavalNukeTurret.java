package newhorizon.expand.block.turrets;

import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.util.Tmp;
import mindustry.gen.Building;
import mindustry.graphics.Layer;
import mindustry.type.Item;
import mindustry.type.UnitType;
import mindustry.world.blocks.defense.turrets.ItemTurret;
import mindustry.world.blocks.defense.turrets.Turret;
import mindustry.world.blocks.payloads.Payload;
import mindustry.world.blocks.payloads.UnitPayload;
import mindustry.world.draw.DrawTurret;

/**
 * A turret that fires nukes as missiles. Its ammo is the nuke itself: a nuke of one of {@link #nukes} that flies in (the Enter Payload command),
 * comes on a payload conveyor or out of a builder is used up and gives {@link #roundsPerNuke} rounds (the {@link #round} item stands for one
 * in the game's ammo list, so the usual ammo bar and reload work; conveyors cannot feed it items). It only takes a nuke while that many more fit.
 */
public class NavalNukeTurret extends ItemTurret{
	/** The nukes it takes (the radiation nuke, inactive or armed). */
	public UnitType[] nukes = {};
	/** The item standing for one round in the ammo list. */
	public Item round;
	public int roundsPerNuke = 4;

	public NavalNukeTurret(String name){
		super(name);
		acceptsPayload = true;
	}

	public boolean takes(UnitType type){
		for(UnitType t : nukes) if(t == type) return true;
		return false;
	}

	/**
	 * Draws the base and the head, and on the head's rails the missiles still in it: one for each of the first four rounds, as the armed nuke's own sprite
	 * (so after a salvo of two, two rails are empty).
	 */
	public static class RackDraw extends DrawTurret{
		public UnitType missile;
		public float scale = 0.9f;
		/** Where the four rails are, across the head (negative is its left). */
		public float[] rails = {-11f, -4f, 4f, 11f};
		public float forward = 2f;

		/** How many rails hold a missile now. */
		public static int shown(Building build, int rails){
			return build instanceof Turret.TurretBuild ? Math.min(rails, ((Turret.TurretBuild)build).totalAmmo) : 0;
		}

		@Override
		public void draw(Building build){
			super.draw(build);
			if(!(build instanceof Turret.TurretBuild) || missile == null) return;
			Turret.TurretBuild tb = (Turret.TurretBuild)build;
			TextureRegion region = missile.region;
			if(region == null || !region.found()) return;
			int count = shown(build, rails.length);
			Draw.z(Layer.turret + 0.5f);
			Draw.color();
			for(int i = 0; i < count; i++){
				Tmp.v1.trns(tb.rotation, forward - tb.recoilOffset.len()).add(Tmp.v2.trns(tb.rotation - 90f, rails[i]));
				Draw.rect(region, tb.x + Tmp.v1.x, tb.y + Tmp.v1.y, region.width * Draw.scl * scale, region.height * Draw.scl * scale, tb.rotation - 90f);
			}
			Draw.reset();
		}
	}

	public class NavalNukeTurretBuild extends ItemTurretBuild{
		@Override
		public boolean acceptItem(Building source, Item item){
			return false;
		}

		@Override
		public int acceptStack(Item item, int amount, mindustry.gen.Teamc source){
			return 0;
		}

		@Override
		public boolean acceptPayload(Building source, Payload p){
			return p instanceof UnitPayload && takes(((UnitPayload)p).unit.type) && ((UnitPayload)p).unit.team == team && totalAmmo + roundsPerNuke <= maxAmmo;
		}

		@Override
		public void handlePayload(Building source, Payload p){
			if(!(p instanceof UnitPayload) || totalAmmo + roundsPerNuke > maxAmmo) return;
			super.handleItem(null, round);
		}
	}
}
