package newhorizon.content;

import arc.graphics.Color;
import arc.struct.Seq;
import mindustry.ai.UnitStance;
import mindustry.content.Blocks;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.gen.Sounds;
import mindustry.gen.UnitEntity;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.world.blocks.units.UnitFactory;
import newhorizon.content.ricochet.RicochetBlocks;
import newhorizon.expand.units.ablility.SelfDestructAbility;

import static mindustry.type.ItemStack.with;

/** Units for trying things out. */
public class TestUnits{
	/** The Ricochet bolt the Test Unit leaves behind: its arcs never run out of jumps. */
	public static newhorizon.expand.bullets.ricochet.RicochetBulletType deathBolt;
	public static UnitType testUnit;

	public static void load(){
		Color c = Color.valueOf("ff7fd0");
		//An endless chain: the arcs jump from target to target (back to one already hit when none is fresh) until nothing is left in reach.
		deathBolt = RicochetBlocks.bolt(Integer.MAX_VALUE, c, 30f, null, 60f);
		deathBolt.hopDelay = 10f;
		deathBolt.homingPower = 0.08f;
		deathBolt.homingRange = 240f;

		testUnit = new UnitType("test-unit"){{
			constructor = UnitEntity::create;
			flying = true;
			lowAltitude = true;
			health = 200f;
			speed = 2.2f;
			accel = 0.08f;
			drag = 0.04f;
			rotateSpeed = 6f;
			hitSize = 10f;
			engineOffset = 6f;
			engineSize = 2.4f;
			drawCell = false;
			outlineRadius = 1;
			outlineColor = Color.valueOf("1b1b22");
			deathExplosionEffect = Fx.dynamicExplosion;
			//No gun: when it is destroyed (shot down, or by the Self destruct button / key) it lets one Ricochet bolt go.
			weapons.add(new Weapon(){{
				x = 0f;
				y = 0f;
				mirror = false;
				rotate = false;
				reload = 1f;
				shootCone = 360f;
				shootOnDeath = true;
				controllable = false;
				autoTarget = false;
				shootSound = Sounds.none;
				bullet = deathBolt;
			}});
			abilities.add(new SelfDestructAbility(){{
				stance = OrbUnits.selfDestructStance;
				radius = 40f;
				color = c;
			}});
			stances = Seq.with(UnitStance.stop, OrbUnits.selfDestructStance);
		}};

		((UnitFactory)Blocks.groundFactory).plans.add(new UnitFactory.UnitPlan(testUnit, 60f, with(Items.copper, 1)));
	}
}
