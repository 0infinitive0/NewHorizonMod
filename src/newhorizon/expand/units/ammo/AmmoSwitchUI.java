package newhorizon.expand.units.ammo;

import arc.Core;
import arc.Events;
import arc.scene.event.Touchable;
import arc.scene.ui.layout.Table;
import arc.util.Strings;
import mindustry.Vars;
import mindustry.game.EventType;
import mindustry.gen.Call;
import mindustry.ui.Styles;

/** The bar of ammunition buttons a pilot gets while flying a unit that can switch, and the message that carries the choice to the server. */
public class AmmoSwitchUI{
	private static final String packet = "nh-ammo";
	/** The ability the bar was last built for: a different kind of unit may offer other ammunition. */
	private static Object shown;

	/** Called from the mod's init, on clients and servers alike. */
	public static void init(){
		if(Vars.netServer != null){
			Vars.netServer.addPacketHandler(packet, (player, text) -> {
				AmmoSwitchAbility ammo = AmmoSwitchAbility.of(player.unit());
				if(ammo != null) ammo.select(Strings.parseInt(text, 0));
			});
		}
		if(!Vars.headless) Events.on(EventType.ClientLoadEvent.class, e -> install());
	}

	private static AmmoSwitchAbility mine(){
		return Vars.player == null || Vars.player.dead() ? null : AmmoSwitchAbility.of(Vars.player.unit());
	}

	private static void select(int index){
		AmmoSwitchAbility ammo = mine();
		if(ammo == null) return;
		ammo.select(index);
		if(Vars.net.client()) Call.serverPacketReliable(packet, Integer.toString(index));
	}

	private static void install(){
		Table root = new Table();
		root.name = "nh-ammo-hud";
		root.setFillParent(true);
		root.touchable = Touchable.childrenOnly;
		root.bottom();
		Table bar = new Table();
		root.add(bar).padBottom(70f);
		root.visibility = () -> Vars.state.isGame() && Vars.ui.hudfrag.shown && mine() != null;
		root.update(() -> {
			AmmoSwitchAbility ammo = mine();
			Object key = ammo == null ? null : ammo.types;
			if(key == shown) return;
			shown = key;
			bar.clear();
			if(ammo != null) build(bar, ammo);
		});
		Vars.ui.hudGroup.addChild(root);
	}

	private static void build(Table bar, AmmoSwitchAbility ammo){
		bar.table(Styles.black6, t -> {
			t.margin(6f);
			t.label(() -> {
				AmmoSwitchAbility a = mine();
				return a == null ? "" : Core.bundle.format("bar.nh-ammo", a.current().localized());
			}).colspan(ammo.types.size).padBottom(4f).row();
			for(int i = 0; i < ammo.types.size; i++){
				int index = i;
				t.button(ammo.types.get(i).icon(), Styles.clearNoneTogglei, 32f, () -> select(index)).size(48f)
				.checked(b -> mine() != null && mine().index() == index)
				.tooltip(ammo.types.get(i).localized());
			}
		});
	}
}
