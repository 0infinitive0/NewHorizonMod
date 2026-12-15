package newhorizon.expand.block.nuke;

import arc.Core;
import arc.Events;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.graphics.g2d.Fill;
import arc.input.KeyCode;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.scene.event.Touchable;
import arc.scene.ui.ImageButton;
import arc.scene.ui.layout.Table;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.game.EventType;
import mindustry.gen.Building;
import mindustry.gen.Icon;
import mindustry.graphics.Layer;
import mindustry.input.Binding;
import mindustry.ui.Styles;
import newhorizon.expand.units.nuke.NukeDefense;

/**
 * Picking a launcher's target on the map: the launcher's menu closes and the camera is let go of, so it can be panned (the movement
 * keys, or dragging with the mouse or a finger; the wheel zooms as usual). A click or tap that was not a drag sets the target; escape or
 * a right click cancels. Only one launcher waits at a time.
 */
public class NukeTargeting{
	/** The block waiting for a target: a Nuke Launcher, or any block that takes a {@code Vec2} configuration (the Weather Crafter). */
	private static Building pending;
	/** How far from the block a target may be picked; zero or less means anywhere. */
	private static float pendingRange;
	private static long startFrame;
	private static boolean hooked;
	/** A press that may turn out to be a drag, and where it began on the screen. */
	private static boolean touching, dragged;
	private static float downX, downY;

	/** How far a press has to move on the screen before it counts as a drag, in pixels. */
	private static final float dragThreshold = 12f;
	/** How fast a heading turns while a rotate key or button is held, in degrees per tick. */
	private static final float turnSpeed = 1.8f;
	/** How far one notch of the scroll wheel turns a heading, in degrees. */
	private static final float scrollStep = 15f;

	/** What is shown at the cursor while a spot is picked for a storm, and the heading the player is turning. */
	private static Preview preview;
	/** The on-screen rotate and cancel buttons, for devices without the keys. */
	private static Table hud;

	/**
	 * A storm as the picker shows it: the area it covers is drawn around the cursor and, if it has a heading, an arrow along it that can be
	 * turned (the left and right arrow keys, or the buttons) before the click. When there is one the click sends a {@code Vec2[]}:
	 * the spot, and the heading in the x of a second {@code Vec2}.
	 */
	public static class Preview{
		/** The radius of the area it covers, in world units; zero or less draws none. */
		public float radius;
		/** Whether it has a heading the player can turn. */
		public boolean directional;
		/** How far its centre travels along the heading, in world units; zero draws a short arrow only. */
		public float reach;
		/** Degrees, counter-clockwise from the right. Starts as the one given and is turned by the player. */
		public float heading;
		public Color color = Color.scarlet;

		public Preview(float radius, boolean directional, float reach, float heading, Color color){
			this.radius = radius;
			this.directional = directional;
			this.reach = reach;
			this.heading = Mathf.mod(heading, 360f);
			if(color != null) this.color = color;
		}

		public void turn(float degrees){
			heading = Mathf.mod(heading + degrees, 360f);
		}
	}

	public static void begin(NukeLauncher.NukeLauncherBuild launcher){
		begin(launcher, -1f);
	}

	/** Starts picking a point on the map for {@code block}: a click sends it as a {@code Vec2} configuration, within {@code range} of the block if that is above zero. */
	public static void begin(Building block, float range){
		begin(block, range, null);
	}

	/** Like {@link #begin(Building, float)}, and shows {@code storm} at the cursor; the click then sends the spot and heading as a {@code Vec2[]}. */
	public static void begin(Building block, float range, Preview storm){
		if(Vars.headless) return;
		if(!hooked){
			hooked = true;
			Events.run(EventType.Trigger.update, NukeTargeting::tick);
			Events.run(EventType.Trigger.draw, NukeTargeting::draw);
			Events.on(EventType.ResetEvent.class, e -> finish());
		}
		//Locks the player's own controls while a target is being picked: the movement keys pan the camera instead of moving the unit, and the
		//camera stops following the unit.
		if(!Vars.control.input.inputLocks.contains(lock)) Vars.control.input.inputLocks.add(lock);
		pending = block;
		pendingRange = range;
		preview = storm;
		touching = dragged = false;
		startFrame = Core.graphics.getFrameId();
		Vars.control.input.config.hideConfig();
		Vars.ui.showInfoToast(Core.bundle.get(storm != null && storm.directional ? "nh.weather.pickturn" : "nh.nuke.pick"), 6f);
		if(storm != null) showHud(storm);
	}

	/** The heading read-out, the two turn buttons (held to keep turning) and a cancel button, at the bottom of the screen. */
	private static void showHud(Preview storm){
		hideHud();
		Table root = new Table();
		root.name = "nh-pick-hud";
		root.setFillParent(true);
		root.touchable = Touchable.childrenOnly;
		root.bottom();
		root.table(Styles.black6, t -> {
			t.margin(6f);
			if(storm.directional){
				ImageButton left = t.button(Icon.undo, Styles.defaulti, () -> {}).size(48f).get();
				left.update(() -> {
					if(left.isPressed()) storm.turn(turnSpeed * Time.delta);
				});
				t.label(() -> Core.bundle.format("nh.weather.heading", Math.round(storm.heading))).width(110f).get().setAlignment(arc.util.Align.center);
				ImageButton right = t.button(Icon.redo, Styles.defaulti, () -> {}).size(48f).get();
				right.update(() -> {
					if(right.isPressed()) storm.turn(-turnSpeed * Time.delta);
				});
			}
			t.button(Icon.cancel, Styles.defaulti, NukeTargeting::finish).size(48f).padLeft(storm.directional ? 12f : 0f);
		}).padBottom(70f);
		hud = root;
		Vars.ui.hudGroup.addChild(root);
	}

	private static void hideHud(){
		if(hud != null){
			if(Core.scene.getScrollFocus() == hud) Core.scene.setScrollFocus(null);
			hud.remove();
			hud = null;
		}
	}

	public static boolean waiting(){
		return pending != null;
	}

	/** Held by the input handler while a pick is under way. */
	private static final arc.func.Boolp lock = () -> pending != null;

	/** Ends the pick and gives the camera back. */
	private static void finish(){
		pending = null;
		preview = null;
		touching = dragged = false;
		hideHud();
	}

	private static void tick(){
		if(pending == null) return;
		if(!pending.isValid() || !Vars.state.isGame()){
			finish();
			return;
		}
		if(Core.input.keyTap(KeyCode.escape) || Core.input.keyTap(KeyCode.mouseRight)){
			finish();
			return;
		}

		if(!Core.scene.hasField() && !Core.scene.hasKeyboard()){
			if(preview != null && preview.directional){
				//The arrow keys turn the heading; the left one counter-clockwise, as on the map.
				if(Core.input.keyDown(KeyCode.left)) preview.turn(turnSpeed * Time.delta);
				if(Core.input.keyDown(KeyCode.right)) preview.turn(-turnSpeed * Time.delta);
				//The scroll wheel turns it too, a notch at a time (up is counter-clockwise). Holding the scroll focus on the pick bar keeps the
				//same wheel from also zooming the camera.
				if(hud != null && Core.scene.getScrollFocus() != hud) Core.scene.setScrollFocus(hud);
				float wheel = Core.input.axis(KeyCode.scroll);
				if(wheel != 0f) preview.turn(wheel * scrollStep);
			}
			float speed = (Core.input.keyDown(Binding.boost) ? 14f : 7f) * Time.delta;
			float dx = Core.input.axis(Binding.moveX), dy = Core.input.axis(Binding.moveY);
			if(dx != 0f || dy != 0f) Core.camera.position.add(Tmp.v1.set(dx, dy).nor().scl(speed));
		}

		if(Core.input.justTouched() && Core.graphics.getFrameId() > startFrame && !Core.scene.hasMouse()){
			touching = true;
			dragged = false;
			downX = Core.input.mouseX();
			downY = Core.input.mouseY();
		}
		if(!touching) return;

		if(Core.input.isTouched()){
			if(!dragged && Mathf.dst(Core.input.mouseX(), Core.input.mouseY(), downX, downY) > dragThreshold) dragged = true;
			if(dragged){
				//The map follows the finger: the camera goes the other way.
				float scale = Core.camera.width / Core.graphics.getWidth();
				Core.camera.position.add(-Core.input.deltaX() * scale, -Core.input.deltaY() * scale);
			}
		}else{
			touching = false;
			if(!dragged && !Core.scene.hasMouse()){
				Vec2 world = Core.input.mouseWorld();
				if(pendingRange > 0f && pending.dst(world.x, world.y) > pendingRange){
					Vars.ui.showInfoToast(Core.bundle.get("nh.weather.toofar"), 3f);
					return;
				}
				if(NukeDefense.cloaked(pending.team, world.x, world.y)){
					//Hidden by an enemy cloak: it cannot be targeted, keep picking.
					Vars.ui.showInfoToast(Core.bundle.get("nh.nuke.cloaked"), 3f);
					return;
				}
				pending.configure(preview == null ? new Vec2(world.x, world.y) : new Vec2[]{new Vec2(world.x, world.y), new Vec2(preview.heading, 0f)});
				finish();
			}
		}
	}

	/**
	 * The storm at the cursor: the area it covers, and for one with a heading an arrow along it (for a storm that travels, the whole path
	 * with the area it would end on). Grey when the spot cannot be picked.
	 */
	private static void drawPreview(Vec2 at, boolean blocked){
		Preview p = preview;
		Color c = blocked ? Color.gray : p.color;
		if(p.radius > 0f){
			Draw.color(c, 0.14f);
			Fill.circle(at.x, at.y, p.radius);
			Draw.color(c, 0.9f);
			Lines.stroke(2f);
			Lines.circle(at.x, at.y, p.radius);
		}
		if(!p.directional) return;

		float dx = Mathf.cosDeg(p.heading), dy = Mathf.sinDeg(p.heading);
		//The shaft starts at the edge of the area so it does not cover it; a storm that stays has a short arrow.
		float from = Math.max(p.radius, 16f) * 0.35f;
		float len = p.reach > 0f ? p.reach : Math.max(p.radius, 32f) * 1.6f;
		float ex = at.x + dx * len, ey = at.y + dy * len;
		Draw.color(c, 0.85f);
		Lines.stroke(2.5f);
		if(p.reach > 0f){
			//Where it ends up: the same area, fainter, with the path dashed up to it. (It bends on the way, so this is the general run.)
			Lines.dashLine(at.x + dx * from, at.y + dy * from, ex, ey, Math.max(2, (int)(len / 18f)));
			if(p.radius > 0f){
				Draw.color(c, 0.07f);
				Fill.circle(ex, ey, p.radius);
				Draw.color(c, 0.5f);
				Lines.stroke(1.5f);
				Lines.circle(ex, ey, p.radius);
			}
		}else{
			Lines.line(at.x + dx * from, at.y + dy * from, ex, ey);
		}
		//The arrowhead at the end, and a knob where the arrow leaves the area, to show it can be turned.
		Draw.color(c, 0.95f);
		float head = 16f + Math.min(p.radius, 120f) * 0.1f;
		Fill.tri(ex, ey, ex - dx * head - dy * head * 0.55f, ey - dy * head + dx * head * 0.55f, ex - dx * head + dy * head * 0.55f, ey - dy * head - dx * head * 0.55f);
		Fill.circle(at.x + dx * from, at.y + dy * from, 4f);
	}

	/** A cross and a line from the launcher at the cursor, so it is clear where the nuke would go. */
	private static void draw(){
		if(pending == null || !pending.isValid() || touching && dragged) return;
		Vec2 world = Core.input.mouseWorld();
		Draw.z(Layer.overlayUI);
		boolean tooFar = pendingRange > 0f && pending.dst(world.x, world.y) > pendingRange;
		if(pendingRange > 0f){
			Draw.color(Color.white, 0.35f);
			Lines.stroke(1.2f);
			Lines.circle(pending.x, pending.y, pendingRange);
		}
		boolean blocked = tooFar || NukeDefense.cloaked(pending.team, world.x, world.y);
		if(preview != null) drawPreview(world, blocked);
		Draw.color(blocked ? Color.gray : Color.scarlet, 0.8f);
		Lines.stroke(1.5f);
		Lines.dashLine(pending.x, pending.y, world.x, world.y, (int)(pending.dst(world.x, world.y) / 14f));
		Lines.circle(world.x, world.y, 14f);
		Lines.line(world.x - 20f, world.y, world.x + 20f, world.y);
		Lines.line(world.x, world.y - 20f, world.x, world.y + 20f);
		Draw.reset();
	}
}
