package newhorizon.content;

import arc.graphics.Color;
import arc.struct.Seq;
import mindustry.ai.UnitStance;
import mindustry.ai.types.DefenderAI;
import mindustry.content.Blocks;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.entities.abilities.EnergyFieldAbility;
import mindustry.gen.UnitEntity;
import mindustry.type.UnitType;
import mindustry.world.blocks.units.UnitFactory;
import newhorizon.expand.units.ablility.SelfDestructAbility;
import newhorizon.expand.units.ablility.SelfDestructStance;
import newhorizon.expand.units.ablility.SplitAbility;

import static mindustry.type.ItemStack.with;

/**
 * The Aegis Orb: a small flying orb with no weapon whose energy field (the one the Aegires has) strikes enemies around it with lightning and mends
 * friendly units, itself included. At full health it divides in two (see {@link SplitAbility}); the copies mend each other back to full and divide again,
 * until the unit cap stops them. Built in the Air Factory.
 */
public class OrbUnits{
	public static UnitType aegisOrb;
	public static UnitStance selfDestructStance;

	public static void load(){
		selfDestructStance = new SelfDestructStance();
		aegisOrb = new UnitType("aegis-orb"){{
			constructor = UnitEntity::create;
			//The Oct's AI: it escorts the nearest friendly unit (else the core), and its field does the work around that unit.
			aiController = DefenderAI::new;
			flying = true;
			lowAltitude = true;
			health = 240f;
			armor = 1f;
			speed = 2.1f;
			accel = 0.07f;
			drag = 0.05f;
			rotateSpeed = 20f;
			faceTarget = false;
			hitSize = 7f;
			//No weapon: its reach is the field's.
			range = 88f;
			maxRange = 88f;
			engineSize = 0f;
			drawCell = false;
			outlineRadius = 1;
			outlineColor = Color.valueOf("17202b");
			deathExplosionEffect = Fx.dynamicExplosion;
			abilities.add(new EnergyFieldAbility(12f, 35f, 88f){{
				statusDuration = 60f * 2f;
				maxTargets = 5;
				healPercent = 6f;
				sameTypeHealMult = 1f;
				color = Color.valueOf("7fe0ff");
				effectRadius = 3f;
			}});
			abilities.add(new SplitAbility());
			abilities.add(new SelfDestructAbility(){{ stance = selfDestructStance; }});
			stances = Seq.with(UnitStance.stop, selfDestructStance);
		}};

		((UnitFactory)Blocks.airFactory).plans.add(new UnitFactory.UnitPlan(aegisOrb, 60f * 15f, with(Items.silicon, 30, Items.titanium, 20, Items.lead, 20)));
	}
}
