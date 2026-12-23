package newhorizon.content.nuke;

import arc.graphics.Color;
import mindustry.content.Fx;
import mindustry.entities.abilities.MoveEffectAbility;
import mindustry.gen.Sounds;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import newhorizon.NewHorizon;
import newhorizon.expand.units.maw.MawFx;
import newhorizon.expand.units.torpedo.TorpedoBlastBulletType;
import newhorizon.expand.units.torpedo.TorpedoUnitType;

/**
 * The torpedo: a missile unit that sails on water. It is a unit type only, with nothing yet that launches it. It homes on what is in front of it,
 * goes off on touching it or when its fuel (fourteen seconds) runs out, and its blast is made for ships: a naval unit takes two and a half times as
 * much as anything else, and buildings only a little over half.
 */
public class TorpedoUnits{
	public static UnitType torpedo;

	public static void load(){
		Color glow = Color.valueOf("7fe0ff");

		torpedo = new TorpedoUnitType(NewHorizon.name("torpedo")){{
			outlineColor = Color.valueOf("14202a");
			speed = 4f;
			accel = 0.15f;
			drag = 0.08f;
			rotateSpeed = 4f;
			baseRotateSpeed = 4f;
			lifetime = 60f * 14f;
			health = 60f;
			armor = 0f;
			//Frail, but nothing can target it: turrets and units never pick it, and (a quirk of untargetable units) ordinary bullets and splash pass it by.
			//Only damage dealt straight to the unit (status effects, pulses, a direct hit's damage call) hurts it, and 60 health does not last against that.
			targetable = false;
			hitSize = 14f;
			//It looks for ships 800 away, turns on the nearest and goes off when it is within 36 of it.
			range = 14f;
			maxRange = 800f;
			singleTarget = true;
			homingDelay = 24f;
			targetAir = false;
			targetPriority = 0f;
			faceTarget = true;
			trailLength = 24;
			trailColor = engineColor = glow;
			engineSize = 2.6f;
			engineOffset = 20f;
			engineLayer = mindustry.graphics.Layer.effect;
			waveTrailX = 0f;
			waveTrailY = -20f;
			trailScl = 1.6f;
			deathExplosionEffect = Fx.none;
			loopSoundVolume = 0.06f;

			abilities.add(new MoveEffectAbility(){{
				effect = MawFx.torpedoWake;
				rotation = 180f;
				y = -20f;
				color = Color.valueOf("bfeaff");
				interval = 9f;
			}});

			weapons.add(new Weapon(){{
				shootCone = 360f;
				mirror = false;
				reload = 1f;
				shootOnDeath = true;
				shootSound = Sounds.explosionPlasmaSmall;
				bullet = new TorpedoBlastBulletType(900f, 95f){{
					navalDamage = 1350f;
					despawnHit = true;
					rangeOverride = 36f;
					collidesAir = false;
					buildingDamageMultiplier = 0.55f;
					scaledSplashDamage = true;
					hitColor = lightColor = trailColor = glow;
					hitShake = despawnShake = 8f;
					hitSound = despawnSound = Sounds.none;
					shootEffect = Fx.massiveExplosion;
				}};
			}});
		}};
	}
}
