package newhorizon.expand.units.ammo;

import arc.Core;
import arc.scene.ui.layout.Table;
import arc.struct.Seq;
import arc.util.Nullable;
import mindustry.Vars;
import mindustry.ai.types.CommandAI;
import mindustry.entities.abilities.Ability;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Unit;
import mindustry.ui.Bar;

/**
 * Lets a unit change what its {@link AmmoWeapon}s fire. The loaded kind is kept in {@link #data}, which the game saves with the unit and sends
 * to other players. A commanded unit takes it from its command buttons; a pilot picks it on the bar of {@link AmmoSwitchUI}, and the unit
 * keeps the pilot's choice when they leave it.
 */
public class AmmoSwitchAbility extends Ability{
	/** The kinds, the standard one first. Shared by every copy of the ability. */
	public Seq<Ammo> types;
	/** Whether a pilot had the unit last, so that its buttons need to be brought in line with the pilot's choice. */
	protected boolean piloted;
	/** The kind the guns were last seen with, or -1 before the first look. */
	protected int loaded = -1;

	public AmmoSwitchAbility(Ammo... types){
		this.types = Seq.with(types);
	}

	/** The ability on a unit, or null if it has none. */
	public static @Nullable AmmoSwitchAbility of(@Nullable Unit unit){
		if(unit == null) return null;
		for(Ability ability : unit.abilities){
			if(ability instanceof AmmoSwitchAbility ammo) return ammo;
		}
		return null;
	}

	public int index(){
		int i = (int)data;
		return i >= 0 && i < types.size ? i : 0;
	}

	public Ammo current(){
		return types.get(index());
	}

	public void select(int index){
		data = index >= 0 && index < types.size ? index : 0;
	}

	@Override
	public void update(Unit unit){
		//Other players' games are told the loaded kind along with the unit.
		if(!Vars.net.client()) choose(unit);
		//A change of ammunition lets the guns run down: they spin up again from the start. Every game works this out for itself.
		int now = index();
		if(loaded != -1 && now != loaded){
			for(WeaponMount mount : unit.mounts){
				if(mount.weapon instanceof AmmoWeapon) mount.warmup = 0f;
			}
		}
		loaded = now;
	}

	/** Takes the choice from the command buttons, or brings them in line with a pilot's. */
	protected void choose(Unit unit){
		if(unit.isPlayer()){
			piloted = true;
			return;
		}
		if(!(unit.controller() instanceof CommandAI ai)) return;

		if(piloted){
			piloted = false;
			Ammo chosen = current();
			for(Ammo a : types){
				if(a.stance != null && a != chosen) ai.disableStance(a.stance);
			}
			if(chosen.stance != null) ai.setStance(chosen.stance);
			return;
		}

		int picked = 0;
		for(int i = 1; i < types.size; i++){
			if(types.get(i).stance != null && ai.hasStance(types.get(i).stance)){
				picked = i;
				break;
			}
		}
		data = picked;
	}

	@Override
	public String localized(){
		return Core.bundle.get("ability.nh-ammo-switch", "Switchable ammo");
	}

	@Override
	public void addStats(Table t){
		float width = 350f;
		for(Ammo a : types){
			t.add("[accent]" + a.localized() + "[]: " + a.description()).width(width).wrap().left();
			t.row();
		}
	}

	@Override
	public void displayBars(Unit unit, Table bars){
		bars.add(new Bar(
			() -> Core.bundle.format("bar.nh-ammo", current().localized()),
			() -> current().color,
			() -> 1f)).row();
	}
}
