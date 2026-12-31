package newhorizon.content.nuke;

import arc.graphics.Color;
import arc.struct.Seq;
import mindustry.content.Blocks;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.entities.abilities.MoveEffectAbility;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.Sounds;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.world.blocks.units.UnitFactory;
import newhorizon.NewHorizon;
import newhorizon.expand.units.maw.MawFx;
import newhorizon.expand.units.maw.TorpedoWeapon;
import newhorizon.expand.units.stealth.SubmergeAbility;
import newhorizon.expand.units.torpedo.TorpedoAI;
import newhorizon.expand.units.torpedo.TorpedoBlastBulletType;
import newhorizon.expand.units.torpedo.TorpedoUnitType;
import newhorizon.expand.units.unitType.SubmarineUnitType;

import static mindustry.type.ItemStack.with;

/**
 * The submarine: a boat that only a radar or another submarine can find, with two torpedo tubes in its bow for use against ships only. Built in the Naval Factory from the base game's items.
 * Its torpedo is a small brother of the Abyssal Maw's.
 */
public class SubmarineUnits{
	public static UnitType submarine, subTorpedo;

	public static void load(){
		Color glow = Color.valueOf("7fe0ff");

		subTorpedo = new TorpedoUnitType("sub-torpedo"){{
			outlineColor = Color.valueOf("14202a");
			//Half of this at launch; the AI doubles it while it has an open line to its target.
			speed = 1.8f;
			accel = 0.15f;
			drag = 0.08f;
			rotateSpeed = 5f;
			baseRotateSpeed = 5f;
			lifetime = 60f * 8f;
			health = 40f;
			hittable = true;
			targetable = false;
			hitSize = 9f;
			//It goes off within its weapon's reach of the target, and looks for one this far out.
			range = 12f;
			maxRange = 420f;
			singleTarget = true;
			homingDelay = 12f;
			targetAir = false;
			faceTarget = true;
			trailLength = 14;
			trailColor = engineColor = glow;
			engineSize = 1.6f;
			engineOffset = 11f;
			engineLayer = mindustry.graphics.Layer.effect;
			waveTrailX = 0f;
			waveTrailY = -10f;
			trailScl = 1f;
			deathExplosionEffect = Fx.none;
			loopSoundVolume = 0.04f;
			controller = u -> {
				TorpedoAI ai = new TorpedoAI();
				ai.shipsOnly = true;
				return ai;
			};

			abilities.add(new MoveEffectAbility(){{
				effect = MawFx.torpedoWake;
				rotation = 180f;
				y = -11f;
				color = Color.valueOf("bfeaff");
				interval = 9f;
			}});

			weapons.add(new Weapon(){{
				shootCone = 360f;
				mirror = false;
				reload = 1f;
				shootOnDeath = true;
				shootSound = Sounds.explosionPlasmaSmall;
				bullet = new TorpedoBlastBulletType(120f, 40f){{
					navalDamage = 180f;
					despawnHit = true;
					rangeOverride = 28f;
					collidesAir = false;
					hitColor = lightColor = trailColor = glow;
					hitShake = despawnShake = 3f;
					hitSound = despawnSound = Sounds.none;
					shootEffect = Fx.massiveExplosion;
				}};
			}});
		}};

		BulletType launch = new BulletType(0f, 0f){{
			spawnUnit = subTorpedo;
			rangeOverride = 320f;
			hittable = false;
			absorbable = false;
			collides = false;
			instantDisappear = true;
			hitEffect = despawnEffect = shootEffect = smokeEffect = Fx.none;
		}};

		submarine = new SubmarineUnitType("submarine"){{
			outlineColor = Color.valueOf("14202a");
			outlineRadius = 2;
			health = 700f;
			armor = 4f;
			speed = 0.9f;
			accel = 0.12f;
			drag = 0.12f;
			rotateSpeed = 2.4f;
			hitSize = 18f;
			faceTarget = false;

			//It hears other submarines as far as its torpedoes reach.
			abilities.add(new SubmergeAbility(){{
				sonarRange = 320f;
			}});

			//Two tubes in the bow, fired together every four seconds. They aim and fire by themselves.
			weapons.add(new TorpedoWeapon(NewHorizon.name("sub-tube")){{
				x = 2.5f;
				y = 9f;
				mirror = true;
				alternate = false;
				rotate = true;
				rotateSpeed = 4f;
				//the game doubles this for a mirrored pair
				reload = 120f;
				recoil = 0f;
				shootY = 5f;
				shootCone = 25f;
				shootSound = Sounds.shootMissile;
				bullet = launch;
			}});
		}};

		//Appended to the Naval Factory's plans (saves hold the number of the plan chosen).
		if(Blocks.navalFactory instanceof UnitFactory){
			((UnitFactory)Blocks.navalFactory).plans.add(new UnitFactory.UnitPlan(submarine, 60f * 50f, with(Items.silicon, 60, Items.titanium, 80, Items.graphite, 40)));
		}
	}
}
