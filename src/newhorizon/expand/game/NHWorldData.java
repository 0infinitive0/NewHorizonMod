package newhorizon.expand.game;

import arc.util.Log;
import mindustry.Vars;
import mindustry.io.SaveFileReader;
import mindustry.io.SaveVersion;
import newhorizon.expand.cutscene.MapCutscene;
import newhorizon.expand.cutscene.NHCSS_Core;

import java.io.ByteArrayInputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.IOException;

public class NHWorldData implements SaveFileReader.CustomChunk{
	public static short CURRENT_VER = 1;
	
	public static WorldTileData worldTileData;
	
	public NHWorldData(){
		worldTileData = new WorldTileData();

		//todo
		SaveVersion.addCustomChunk("nh-world-data", this);
		SaveVersion.addCustomChunk("nh-world-tile-data", worldTileData);
	}
	
	public short version = 0;
	public float eventReloadSpeed = -1;
	public boolean jumpGateUsesCoreItems = true;
	public boolean applyEventTriggers = false;
	/** A cutscene's saved state, read before that cutscene was set up. {@link #takeScene} hands it over. */
	private byte[] pendingScene;

	@Override
	public void write(DataOutput stream) throws IOException{
		stream.writeShort(CURRENT_VER);
		
		stream.writeFloat(eventReloadSpeed);
		stream.writeBoolean(jumpGateUsesCoreItems);
		stream.writeBoolean(applyEventTriggers);
		
		if(NHCSS_Core.core.currentScene != null){
			NHCSS_Core.core.currentScene.write(stream);
		}
	}
	
	/**
	 * The whole chunk is taken off the stream before anything is read from it: the game fails the load of a map or a save when part of a
	 * chunk is left over.
	 */
	@Override
	public void read(DataInput stream, int length) throws IOException{
		byte[] data = new byte[length];
		stream.readFully(data);
		read(new DataInputStream(new ByteArrayInputStream(data)));
	}

	@Override
	public void read(DataInput stream) throws IOException{
		pendingScene = null;
		version = stream.readShort();
		
		eventReloadSpeed = stream.readFloat();
		
		if(version > 0){
			jumpGateUsesCoreItems = stream.readBoolean();
			applyEventTriggers = stream.readBoolean();
		}
		
		version = CURRENT_VER;
		
		//What is left is the state of the map's cutscene. Its cutscene is often only set up after the world has loaded (landing without a
		//launching base, or resuming a saved game), so it is kept until then.
		if(stream instanceof DataInputStream in && in.available() > 0){
			if(NHCSS_Core.core.currentScene != null){
				NHCSS_Core.core.currentScene.read(stream);
			}else{
				pendingScene = new byte[in.available()];
				in.readFully(pendingScene);
			}
		}
		
		afterRead();
	}
	
	/** Gives a cutscene that has just been set up the state saved with the world, if it was still waiting for it. */
	public void takeScene(MapCutscene scene){
		if(pendingScene == null) return;
		try{
			scene.read(new DataInputStream(new ByteArrayInputStream(pendingScene)));
		}catch(IOException e){
			Log.err("Failed to read the state of the map's cutscene", e);
		}
		pendingScene = null;
	}

	public void afterRead(){
		if(Vars.headless && (Float.isNaN(eventReloadSpeed) || eventReloadSpeed > 5.55f)){
			eventReloadSpeed = -1;
		}
	}
}
