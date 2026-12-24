package newhorizon.content.nuke;

import arc.graphics.Color;
import mindustry.content.Fx;
import mindustry.entities.abilities.ShieldArcAbility;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.MechUnit;
import mindustry.gen.Sounds;
import mindustry.type.StatusEffect;
import mindustry.type.UnitType;
import newhorizon.NewHorizon;
import newhorizon.expand.units.maw.RampWeapon;

/**
 * The Phalanx: a walker with a pair of machine guns that spin up while they keep firing, and a shield projector that holds an arc of shield
 * in front of it. It faces what it shoots at, so the shield is between it and its target; its sides and back are bare.
 * While the guns fire it braces: it walks and turns far slower, which is the other way to get round the shield.
 */
public class PhalanxUnits{
	public static UnitType phalanx;
	/** On the Phalanx while its guns fire: it walks and turns at this share of its normal rate. */
	public static StatusEffect braced;

	public static void load(){
		braced = new StatusEffect(NewHorizon.name("phalanx-braced")){{
			speedMultiplier = 0.4f;
			color = Color.valueOf("ffb04a");
		}};

		phalanx = new UnitType(NewHorizon.name("phalanx")){{
			constructor = MechUnit::create;
			speed = 0.55f;
			hitSize = 18f;
			health = 1500f;
			armor = 7f;
			rotateSpeed = 3f;
			outlineColor = Color.valueOf("14202a");
			mechFrontSway = 0.6f;
			stepSound = Sounds.mechStep;
			stepSoundVolume = 0.5f;

			//The shield projector: an arc 110 degrees wide, always up while it has charge.
			abilities.add(new ShieldArcAbility(){{
				radius = 34f;
				angle = 110f;
				width = 7f;
				max = 1600f;
				regen = 60f / 60f;
				cooldown = 60f * 8f;
				whenShooting = false;
			}});

			//Twin guns, one each side. Each fires 3 shots a second, rising to about 10 over three seconds of fire: 20 a second from the pair.
			weapons.add(new RampWeapon(NewHorizon.name("phalanx-gun")){{
				autoWhenPiloted = false;
				x = 11.5f;
				y = 0f;
				mirror = true;
				alternate = false;
				rotate = false;
				//a mirrored pair doubles this: each gun starts at 3 shots a second
				reload = 10f;
				rampSpeed = 3.4f;
				linearWarmup = true;
				shootWarmupSpeed = 1f / 180f;
				shootY = 9f;
				recoil = 1.2f;
				inaccuracy = 3f;
				shootCone = 25f;
				shootSound = Sounds.shoot;
				//Firing braces it: slow to walk and to turn until half a second after the last shot.
				shootStatus = braced;
				shootStatusDuration = 30f;
				bullet = new BasicBulletType(8f, 14f){{
					//176 out.
					lifetime = 22f;
					width = 7f;
					height = 13f;
					shrinkY = 0f;
					trailLength = 5;
					trailWidth = 1.4f;
					backColor = lightColor = hitColor = trailColor = Color.valueOf("ffb04a");
					frontColor = Color.white;
					hitEffect = despawnEffect = Fx.hitBulletColor;
					shootEffect = Fx.shootSmall;
					smokeEffect = Fx.none;
				}};
			}});
		}};
	}
}
