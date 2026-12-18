package newhorizon.expand.zmodular;

import arc.math.geom.Intersector;
import arc.math.Angles;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.entities.abilities.Ability;
import mindustry.entities.bullet.ContinuousBulletType;
import mindustry.gen.Bullet;
import mindustry.gen.Call;
import mindustry.gen.Groups;
import mindustry.gen.UnitWaterMove;
import newhorizon.expand.entities.EntityRegister;
import newhorizon.expand.units.maw.MawFx;
import newhorizon.expand.units.maw.PlatingAbility;

/**
 * The entity of the Abyssal Maw: a naval unit whose reactive plating turns away whole shots where the damage lands (see {@link PlatingAbility}).
 *
 * <ul>
 * <li>A shot (a bullet, a blast, an instant beam) that arrives with a charge in stock is turned away whatever its damage; the charge is spent
 * and for a moment nothing hurts the ship and nothing more is spent.</li>
 * <li>Damage from a continuous laser whose beam passes through the ship is not a shot: it passes the plating, ignores armour and is
 * multiplied.</li>
 * <li>Damage over time is not a shot either: it eats the plating charge by charge (each charge soaks a slice of the ship's health, see
 * {@link PlatingAbility#dotCapacity}) and stops the charges coming back for a moment; only what the plating cannot soak reaches the hull, without
 * armour and multiplied.</li>
 * </ul>
 *
 * <p>This class is in the package that sorts last (see {@link ChimeraEntity}): {@link EntityRegister} gives ids in the order of the classes'
 * names, and a class that sorted earlier would move the ids of the others.
 */
public class MawEntity extends UnitWaterMove{
	/** Charges in stock; negative until the first update, when it is filled. */
	public float plating = -1f;
	/** Ticks left of the time in which nothing hurts the ship. */
	public float invuln;
	/** Damage over time being dealt right now, and a continuous laser's damage being dealt right now. */
	private int dot;
	private boolean laser;
	/** Ticks left in which damage over time keeps the charges from coming back. */
	private float dotPause;

	@Override
	public int classId(){
		return EntityRegister.getID(MawEntity.class);
	}

	/** The plating ability of this ship, or null. */
	public PlatingAbility platingAbility(){
		for(Ability a : abilities) if(a instanceof PlatingAbility p) return p;
		return null;
	}

	/** Charges in stock, for drawing: the full number until the first update. */
	public float plating(PlatingAbility p){
		return plating < 0f ? p.max : plating;
	}

	@Override
	public void update(){
		super.update();
		if(Vars.net.client() || dead) return;
		PlatingAbility p = platingAbility();
		if(p == null) return;
		if(plating < 0f) plating = p.max;
		if(invuln > 0f) invuln = Math.max(0f, invuln - Time.delta);
		if(dotPause > 0f) dotPause = Math.max(0f, dotPause - Time.delta);
		else plating = Math.min(p.max, plating + Time.delta / 60f * p.regen);
	}

	@Override
	public void rawDamage(float amount){
		PlatingAbility p = platingAbility();
		if(p == null || amount <= 0f || Vars.net.client()){
			super.rawDamage(amount);
			return;
		}
		if(plating < 0f) plating = p.max;
		//The moment after a charge went: nothing hurts it, and nothing more is spent.
		if(invuln > 0f) return;

		boolean shot = dot == 0 && !laser && !continuousPasses();
		if(shot && plating >= 1f){
			plating -= 1f;
			invuln = p.window;
			Call.effect(MawFx.plateBlock, x, y, hitSize * 0.62f, p.color);
			return;
		}
		super.rawDamage(amount);
	}

	@Override
	public void damage(float amount){
		PlatingAbility p = platingAbility();
		//A continuous laser's tick: no armour, and more of it.
		if(p != null && dot == 0 && !laser && amount > 0f && !Vars.net.client() && continuousPasses()){
			laser = true;
			try{
				super.damagePierce(amount * p.laserMult);
			}finally{
				laser = false;
			}
			return;
		}
		super.damage(amount);
	}

	@Override
	public void damageContinuous(float amount){
		dotHit(amount);
	}

	@Override
	public void damageContinuousPierce(float amount){
		dotHit(amount);
	}

	@Override
	public void damageContinuousArmorMult(float amount, float armorMultiplier){
		dotHit(amount);
	}

	/**
	 * Damage over time: the plating soaks it first, a charge for every slice of the ship's health it deals, and no charge comes back while it
	 * lasts. What the plating cannot soak reaches the hull without armour, and more of it.
	 */
	private void dotHit(float amount){
		PlatingAbility p = platingAbility();
		if(p == null || Vars.net.client()){
			dotDirect(amount, p);
			return;
		}
		if(plating < 0f) plating = p.max;
		//The moment after a charge went: nothing hurts it.
		if(invuln > 0f) return;
		float dmg = amount * p.dotMult * Time.delta;
		if(dmg <= 0f) return;
		dotPause = p.dotPause;
		float cost = dmg / Math.max(1f, maxHealth * p.dotCapacity);
		if(plating > 0f){
			float before = plating;
			float soaked = Math.min(plating, cost);
			plating -= soaked;
			if((int)Math.ceil(before) > (int)Math.ceil(plating)) Call.effect(MawFx.plateBlock, x, y, hitSize * 0.62f, p.color);
			if(soaked >= cost) return;
			dmg *= 1f - soaked / cost;
		}
		dotDirect(dmg / Time.delta / p.dotMult, p);
	}

	/** Damage over time that the plating did not soak: no armour, no plating, and more of it. */
	private void dotDirect(float amount, PlatingAbility p){
		dot++;
		try{
			super.damageContinuousPierce(amount * (p == null ? 1f : p.dotMult));
		}finally{
			dot--;
		}
	}

	/**
	 * Whether an enemy continuous beam has its line through the ship now. Every bullet is looked at, not those the collision tree holds: a beam
	 * that was made this frame is not in the tree yet, and its first hit would count as a shot.
	 */
	public boolean continuousPasses(){
		for(int i = 0; i < Groups.bullet.size(); i++){
			Bullet b = Groups.bullet.index(i);
			if(b.team == team || !(b.type instanceof ContinuousBulletType c)) continue;
			float ex = b.x + Angles.trnsx(b.rotation(), c.length), ey = b.y + Angles.trnsy(b.rotation(), c.length);
			if(Intersector.distanceSegmentPoint(b.x, b.y, ex, ey, x, y) <= hitSize / 2f + 6f) return true;
		}
		return false;
	}

	@Override
	public void write(Writes write){
		super.write(write);
		write.f(plating);
		write.f(invuln);
	}

	@Override
	public void read(Reads read){
		super.read(read);
		plating = read.f();
		invuln = read.f();
	}

	@Override
	public void writeSync(Writes write){
		super.writeSync(write);
		write.f(plating);
		write.f(invuln);
	}

	@Override
	public void readSync(Reads read){
		super.readSync(read);
		plating = read.f();
		invuln = read.f();
	}
}
